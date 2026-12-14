#!/usr/bin/env python3
"""
templates/판매처/ 폴더의 판매처 템플릿 JSON 하나를 골라 판매처마다 로고를 고르고, 저장하면 로컬에 넣는다.

사용법: python3 tools/namu-wiki-thumb-downloader/판매처.py  (자세한 내용은 같은 폴더의 README.md)
  흐름은 제조사.py와 같다(방향키 선택, 스캔, 검토 화면, 저장, 업로드 폴더 복사, SQL 작성, 로컬 DB 실행).
  다른 점: 저장 대상이 shop_group / shop(url 칸 포함) / template_shop_map / SHOP 이미지이다.

  판매처마다 url(로고를 가져올 나무위키 문서, 다른 문서를 빌려도 됨)과 site(DB shop.url에 넣을 사이트 주소)를 적는다.
  사진 찾는 순서: 나무위키 문서의 로고 → 없으면 site의 대표 이미지(og:image) → 둘 다 없으면 이름만 넣는다.
  여러 판매처가 같은 문서를 빌려 같은 로고를 써도 된다(파일은 판매처마다 따로 저장).

로고 후보 찾기는 제조사.py, 문서 받기와 검토 서버는 장르_캐릭터.py의 것을 그대로 쓴다.
"""
import datetime
import json
import re
import shutil
import subprocess
import sys
import tempfile
import time
import urllib.parse
from pathlib import Path

import 장르_캐릭터 as base
import 제조사 as maker

TEMPLATES_DIR = base.TOOLS_DIR / "templates" / "판매처"
IMAGE_SUB_DIR = "template/thumbnail-image/template-shop"
SITE_SCORE = 2


def find_site_image(page, site):
    # 사이트 대표 이미지: og:image (속성 순서가 사이트마다 달라 둘 다 본다). 상대 주소는 사이트 기준으로 바꾼다
    for pattern in (r"<meta[^>]+property=[\"']og:image[\"'][^>]+content=[\"']([^\"']+)",
                    r"<meta[^>]+content=[\"']([^\"']+)[\"'][^>]+property=[\"']og:image"):
        match = re.search(pattern, page, re.IGNORECASE)

        if match:
            return urllib.parse.urljoin(site, match.group(1).strip())

    return None


def scan_site(item, site):
    # 나무위키 로고가 없을 때: 사이트 대표 이미지를 확신 낮음 후보로 올린다
    page = base.fetch(site).decode("utf-8", "ignore")
    source = find_site_image(page, site)

    if not source:
        raise RuntimeError("사이트에 대표 이미지가 없습니다")

    item["title"] = item["title"] or (base.find_title(page) or site)
    item["url"] = item["url"] or site
    item["candidates"] = [{"source": source, "alt": "사이트 대표 이미지", "side": 0, "score": SITE_SCORE, "origin": "사이트 대표"}]
    item["confidence"] = "low"


def build_item(item_id, entry):
    item = {"id": item_id, "url": entry["url"], "title": "", "name": entry["name"], "template": entry["template"], "genre": "",
            "file": entry["file"], "status": "new", "candidates": [], "confidence": "none", "error": None}
    errors = []

    if entry["url"]:
        try:
            page = base.fetch(entry["url"]).decode("utf-8", "ignore")
            title = base.find_title(page)

            if not title:
                raise RuntimeError("문서 제목을 찾지 못했습니다")

            item["title"] = title
            # 상대 주소 후보(나무위키 기본 아이콘 /img/apple_icon.png 등)는 로고가 아니고 받을 수도 없어 뺀다
            candidates = maker.find_logo_candidates(page, title) or base.find_fallback_candidates(page)
            item["candidates"] = [candidate for candidate in candidates if candidate["source"].startswith("http")]

            if item["candidates"]:
                item["confidence"] = "high" if item["candidates"][0]["score"] >= maker.LOGO_TITLE_SCORE else "low"
        except Exception as error:
            errors.append("문서: " + str(error))

    if not item["candidates"] and entry["site"]:
        try:
            scan_site(item, entry["site"])
        except Exception as error:
            errors.append("사이트: " + str(error))

    # 사진을 끝내 못 찾으면 이름만 넣는다(사진은 따로 한 건씩). 이유는 터미널에만 보여 준다
    if not item["candidates"]:
        item["nameOnly"] = True
        item["note"] = " / ".join(errors) or "사진을 찾지 못했습니다"

    return item


def name_only_item(item_id, entry):
    # 문서도 사이트도 없는 판매처(행사 등): 스캔하지 않고 이름만 넣는다
    return {"id": item_id, "url": "", "title": "", "name": entry["name"], "template": entry["template"], "genre": "",
            "file": "", "status": "new", "candidates": [], "confidence": "none", "error": None, "nameOnly": True}


def read_input(json_path):
    # {"template": 이름, "shops": [{"name", "url": 나무위키 주소 또는 "", "site": 사이트 주소 또는 "", "file": 파일명}],
    #  "groups": [{"template": 상위 이름, "shops": [이름]}]}
    try:
        data = json.loads(json_path.read_text(encoding="utf-8"))
    except Exception as error:
        raise RuntimeError(json_path.name + ": JSON을 읽을 수 없습니다 (" + str(error) + ")")

    if not isinstance(data, dict):
        raise RuntimeError(json_path.name + ": 템플릿 하나({ ... })여야 합니다")

    template = base.normalize(data.get("template", ""))
    shops = data.get("shops") or []
    entries = []
    problems = []
    seen = set()
    files = set()

    if not template:
        problems.append("template이 비어 있습니다")

    if not shops:
        problems.append("shops가 비어 있습니다")

    for shop in shops:
        name = base.normalize(shop.get("name", ""))
        url = urllib.parse.unquote(base.normalize(shop.get("url", "")))
        site = base.normalize(shop.get("site", ""))
        file = base.to_slug(shop.get("file", ""))

        if not name or name == base.DEFAULT_NAME:
            problems.append("이름이 비어 있거나 '" + base.DEFAULT_NAME + "'인 판매처가 있습니다")
            continue

        if url and not url.startswith(base.URL_PREFIX):
            problems.append(name + ": url은 나무위키 주소(" + base.URL_PREFIX + "...)여야 합니다")
            continue

        if site and not re.match(r"https?://", site):
            problems.append(name + ": site는 http(s)://로 시작해야 합니다")
            continue

        if (url or site) and not file:
            problems.append(name + ": file(영문 소문자와 -)이 비어 있습니다")
            continue

        if base.name_key(name) in seen or (file and file in files):
            problems.append(name + ": 이름이나 file이 두 번 있습니다")
            continue

        seen.add(base.name_key(name))
        files.add(file)
        entries.append({"template": template, "genre": "", "name": name, "url": url, "site": site, "file": file})

    # 묶음 하나가 상위(shop_group) 하나이고, 같은 이름의 묶음 템플릿도 만든다. 판매처는 묶음 하나에만 들어간다
    groups = []
    owner = {}

    for group in data.get("groups") or []:
        group_template = base.normalize(group.get("template", ""))
        group_names = [base.normalize(name) for name in group.get("shops") or []]

        if not group_template or group_template == template or group_template == base.DEFAULT_NAME:
            problems.append("묶음 이름이 비어 있거나 전체 템플릿, '" + base.DEFAULT_NAME + "'과 같습니다")
            continue

        if base.name_key(base.default_child_name(group_template)) in [base.name_key(name) for name in group_names]:
            problems.append(group_template + ": '" + base.default_child_name(group_template) + "'은 자동으로 만드는 기본 하위라 적지 않습니다")
            continue

        missing = [name for name in group_names if base.name_key(name) not in seen]

        if not group_names or missing:
            problems.append(group_template + ": shops에 없는 판매처 " + ", ".join(missing) if missing else group_template + ": 판매처가 비어 있습니다")
            continue

        for name in group_names:
            if base.name_key(name) in owner:
                problems.append(name + ": 묶음 " + owner[base.name_key(name)] + ", " + group_template + "에 같이 있습니다(하나만)")
            owner[base.name_key(name)] = group_template

        groups.append({"template": group_template, "shops": group_names})

    unassigned = [entry["name"] for entry in entries if base.name_key(entry["name"]) not in owner]

    if unassigned:
        problems.append("묶음에 없는 판매처 " + ", ".join(unassigned))

    if problems:
        raise RuntimeError(json_path.name + "\n  " + "\n  ".join(problems))

    sites = dict((base.name_key(entry["name"]), entry["site"]) for entry in entries)

    return {"template": template, "groups": groups, "sites": sites}, entries


def load_db_state():
    # 로컬 DB에 이미 있는 판매처 템플릿과 판매처(공식 이미지 유무)
    templates = set(base.name_key(row[0]) for row in base.run_mysql(
        "SELECT name FROM template WHERE template_type = 'SHOP'"))
    shops = {}

    # 판매처 값: 지금 공식 이미지의 file_path (없으면 None). 기본 하위({상위명} 기타)는 빼고 읽는다
    for name, file_path in base.run_mysql(
            "SELECT s.name, (SELECT t.file_path FROM thumbnail_image t WHERE t.user_id IS NULL"
            " AND t.target_type = 'SHOP' AND t.target_id = s.shop_id LIMIT 1) FROM shop s WHERE s.is_default = 0"):
        shops[base.name_key(name)] = None if file_path == "NULL" else file_path

    return templates, shops


def template_info(block, count, db_templates):
    # 검토 화면 머리줄에 쓰는 값 (unit, counter로 "판매처 N곳"이라고 쓴다)
    return {"template": block["template"], "genre": "", "count": count, "unit": "판매처", "counter": "곳",
            "status": "exists" if base.name_key(block["template"]) in db_templates else "new"}


def describe_file(json_path, db_templates):
    # 시작 화면 목록 한 줄
    try:
        block, entries = read_input(json_path)
    except Exception as error:
        return None, "오류: " + str(error).splitlines()[0] + " (선택하면 자세히 보여 줍니다)"

    info = template_info(block, len(entries), db_templates)
    state = "새 템플릿" if info["status"] == "new" else "기존 템플릿에 추가"

    return block, block["template"] + " · 판매처 " + str(len(entries)) + "곳 · 묶음 템플릿 " + str(len(block["groups"])) + "개 · " + state


def write_sql(template, groups, sites, names, images, saved_at):
    # images: [(상위 이름, 판매처 이름, 파일명, 바이트 수)]
    lines = [
        "-- 판매처 템플릿 데이터 (tools/namu-wiki-thumb-downloader/판매처.py가 " + saved_at.strftime("%Y-%m-%d %H:%M:%S") + "에 생성)",
        "-- 적용: mysql -uroot --default-character-set=utf8mb4 miku_miku_reservation < 이 파일",
        "-- 여러 번 실행해도 결과가 같다(이미 있는 템플릿, 판매처, 연결은 건너뛰고 사이트 주소와 이미지는 교체). 설명은 넣지 않는다(NULL).",
        "-- 이미지 파일: {업로드 폴더}/" + IMAGE_SUB_DIR + "/ 아래 " + str(len(images)) + "개 (로컬 " + str(base.UPLOAD_DIR) + ")",
        "-- 상위마다 기본 하위 기타를 만들지만 템플릿에는 넣지 않는다(가져오기가 상위와 함께 연결)",
        "",
        "SET NAMES utf8mb4;",
        "",
        "-- ---------------------------------------------------------------- 템플릿 " + template,
        "INSERT IGNORE INTO template (template_type, name) VALUES ('SHOP', " + base.sql_text(template) + ");",
        "SET @template_id = (SELECT template_id FROM template WHERE template_type = 'SHOP' AND name = " + base.sql_text(template) + ");",
    ]
    saved = set(base.name_key(name) for name in names)

    # 상위마다: 상위와 기본 하위 기타, 하위(사이트 주소), 전체 템플릿 연결, 같은 이름의 묶음 템플릿과 연결
    for group in groups:
        group_names = [name for name in group["shops"] if base.name_key(name) in saved]
        lines += [
            "",
            "-- ---------------------------------------------------------------- 상위 " + group["template"],
            "INSERT IGNORE INTO shop_group (name) VALUES (" + base.sql_text(group["template"]) + ");",
            "SET @group_id = (SELECT shop_group_id FROM shop_group WHERE name = " + base.sql_text(group["template"]) + ");",
            "INSERT IGNORE INTO shop (shop_group_id, name, is_default) VALUES (@group_id, " + base.sql_text(base.default_child_name(group["template"])) + ", 1);",
        ]

        if group_names:
            lines += [
                "INSERT IGNORE INTO shop (shop_group_id, name) VALUES",
                ",\n".join("  (@group_id, " + base.sql_text(name) + ")" for name in group_names) + ";",
            ]

            for name in group_names:
                site = sites.get(base.name_key(name))
                lines.append("UPDATE shop SET url = " + (base.sql_text(site) if site else "NULL")
                             + " WHERE shop_group_id = @group_id AND name = " + base.sql_text(name) + ";")

            lines += [
                "INSERT IGNORE INTO template_shop_map (template_id, shop_id)",
                "SELECT @template_id, shop_id",
                "FROM shop",
                "WHERE shop_group_id = @group_id AND name IN (" + ", ".join(base.sql_text(name) for name in group_names) + ");",
            ]

        lines += [
            "INSERT IGNORE INTO template (template_type, name) VALUES ('SHOP', " + base.sql_text(group["template"]) + ");",
            "INSERT IGNORE INTO template_shop_map (template_id, shop_id)",
            "SELECT t.template_id, s.shop_id",
            "FROM template t JOIN shop s ON s.shop_group_id = @group_id AND s.name IN (" + ", ".join(base.sql_text(name) for name in group["shops"]) + ")",
            "WHERE t.template_type = 'SHOP' AND t.name = " + base.sql_text(group["template"]) + ";",
        ]

    # 판매처 공식 이미지는 지우고 다시 넣는다(사진 교체). 여러 번 실행해도 결과가 같다
    for group_name, name, file_name, size in images:
        path = IMAGE_SUB_DIR + "/" + file_name
        target = ("(SELECT s.shop_id FROM shop s JOIN shop_group g ON g.shop_group_id = s.shop_group_id"
                  " WHERE g.name = " + base.sql_text(group_name) + " AND s.name = " + base.sql_text(name) + ")")
        lines += [
            "",
            "SET @target_id = " + target + ";",
            "DELETE FROM thumbnail_image WHERE user_id IS NULL AND target_type = 'SHOP' AND target_id = @target_id;",
            "INSERT INTO thumbnail_image (user_id, target_type, target_id, file_path, original_name, file_size)",
            "VALUES (NULL, 'SHOP', @target_id, " + base.sql_text(path) + ", " + base.sql_text(file_name) + ", " + str(size) + ");",
        ]

    base.SQL_DIR.mkdir(parents=True, exist_ok=True)
    sql_path = base.SQL_DIR / ("seed-template-shop-" + saved_at.strftime("%Y%m%d-%H%M%S") + ".sql")
    sql_path.write_text("\n".join(lines) + "\n", encoding="utf-8")

    return sql_path


class ShopReviewSession(base.ReviewSession):
    """장르_캐릭터의 검토 상태를 그대로 쓰고 저장만 판매처용으로 바꾼다"""

    def save(self, choices):
        # choices: [{"id": 문서 번호, "candidate": 후보 번호, "file": 파일명}] 제외한 항목은 보내지 않는다
        results = []
        images = []
        names = []
        taken = set()
        folder = base.UPLOAD_DIR / IMAGE_SUB_DIR
        base.OUTPUT_DIR.mkdir(parents=True, exist_ok=True)
        folder.mkdir(parents=True, exist_ok=True)
        report = {"results": results, "copied": 0, "skipped": 0, "sqlFile": None, "dbOk": False, "dbError": None}
        owner = dict((base.name_key(name), group["template"]) for group in self.block["groups"] for name in group["shops"])

        for choice in choices:
            item = self.items[choice["id"]]
            result = {"name": item["name"], "file": None, "side": 0, "skipped": False, "nameOnly": False, "error": None}

            # 문서도 사이트도 없는 판매처, 사진을 못 찾은 판매처는 이름만 넣는다(사진은 따로)
            if item.get("nameOnly") or not item["candidates"]:
                result["nameOnly"] = True
                names.append(item["name"])
                results.append(result)
                continue

            try:
                source, data = self.candidate_image(choice["id"], choice["candidate"])
                extension = source.split("?", 1)[0].rsplit(".", 1)[-1].lower()
                extension = extension if re.fullmatch(r"[a-z0-9]{2,4}", extension) else "img"
                source_path = self.work_dir / ("source-" + str(choice["id"]) + "." + extension)
                source_path.write_bytes(data)
                old = item.get("oldFile")
                own = old.rsplit("/", 1)[-1] if old else None
                name = base.unique_upload_name(IMAGE_SUB_DIR, base.to_slug(choice.get("file", "")) or "shop-{:03d}".format(choice["id"] + 1), taken, own)
                output_path = base.OUTPUT_DIR / (name + ".png")
                side = base.make_contain_png(source_path, output_path, self.work_dir)
                upload_path = folder / output_path.name
                shutil.copyfile(output_path, upload_path)
                taken.add(name)
                images.append((owner[base.name_key(item["name"])], item["name"], output_path.name, upload_path.stat().st_size))
                names.append(item["name"])
                result["file"] = output_path.name
                result["side"] = side
                result["replaced"] = bool(old)

                # 사진을 바꾸면서 파일명이 달라진 옛 파일은 DB 실행이 성공한 뒤 지운다
                if old and old != IMAGE_SUB_DIR + "/" + output_path.name:
                    self.old_files.append(old)
            except Exception as error:
                result["error"] = str(error)

            results.append(result)

        report["copied"] = len(images)
        report["skipped"] = len([r for r in results if r["skipped"] or r["nameOnly"]])

        if not names:
            return report

        sql_path = write_sql(self.block["template"], self.block["groups"], self.block["sites"], names, images, datetime.datetime.now())
        report["sqlFile"] = str(sql_path.relative_to(base.TOOLS_DIR.parents[1]))

        with sql_path.open("rb") as sql_file:
            executed = subprocess.run(base.MYSQL, stdin=sql_file, capture_output=True)

        report["dbOk"] = executed.returncode == 0
        report["dbError"] = executed.stderr.decode("utf-8", "ignore").strip() or None

        if report["dbOk"]:
            for old in self.old_files:
                (base.UPLOAD_DIR / old).unlink(missing_ok=True)

        return report


def choose_file(db_templates):
    files = sorted(TEMPLATES_DIR.glob("*.json"))

    if not files:
        raise RuntimeError(str(TEMPLATES_DIR) + " 에 JSON 파일이 없습니다")

    lines = [describe_file(path, db_templates)[1] for path in files]

    return base.pick_file(files, lines)


def run(json_path, db_templates, db_shops):
    block, entries = read_input(json_path)
    info = template_info(block, len(entries), db_templates)
    state = "새 템플릿" if info["status"] == "new" else "기존 템플릿에 추가"
    print("템플릿 " + block["template"] + " : 판매처 " + str(len(entries)) + "곳, " + state)
    items = []

    for index, entry in enumerate(entries):
        scanned = bool(entry["url"] or entry["site"])
        item = build_item(index, entry) if scanned else name_only_item(index, entry)
        key = base.name_key(entry["name"])

        if key in db_shops:
            item["oldFile"] = db_shops[key]
            item["status"] = "exists-image" if db_shops[key] else "exists"

        items.append(item)
        state = "문서, 사이트 없음 (이름만)" if not scanned else ("이름만 (" + item["note"] + ")" if item.get("note") else item["confidence"])
        print("[" + str(index + 1) + "/" + str(len(entries)) + "] " + entry["name"] + " : " + state)

        if scanned:
            time.sleep(base.REQUEST_INTERVAL_SECONDS)

    work_dir = Path(tempfile.mkdtemp())

    try:
        session = ShopReviewSession(block, info, items, work_dir)
        server, port = base.start_server(session)
        address = "http://127.0.0.1:" + str(port) + "/"
        print("\n검토 화면: " + address + " (저장하면 자동으로 종료됩니다)")
        base.open_browser(address)
        server.serve_forever()
        server.server_close()
    finally:
        shutil.rmtree(work_dir, ignore_errors=True)

    report = session.report

    if not report:
        print("저장하지 않고 종료했습니다")
        return

    failed = [r for r in report["results"] if r["error"]]
    name_only = [r for r in report["results"] if r["nameOnly"]]
    print("저장했습니다 -> " + str(base.OUTPUT_DIR))
    print("업로드 폴더에 복사: " + str(report["copied"]) + "개 (이름만 " + str(len(name_only)) + "곳, 실패 " + str(len(failed)) + "개)")

    for result in failed:
        print("  실패 " + result["name"] + " : " + result["error"])

    if report["sqlFile"]:
        print("SQL 파일: " + report["sqlFile"])
        print("로컬 DB 실행: " + ("성공" if report["dbOk"] else "실패\n" + str(report["dbError"])))


def main():
    try:
        db_templates, db_shops = load_db_state()
        index = choose_file(db_templates)
    except Exception as error:
        print("시작할 수 없습니다\n" + str(error))
        return 1

    if index is None:
        print("고르지 않고 종료했습니다")
        return 0

    json_path = sorted(TEMPLATES_DIR.glob("*.json"))[index]

    try:
        run(json_path, db_templates, db_shops)
    except Exception as error:
        print("진행할 수 없습니다\n" + str(error))
        return 1

    return 0


if __name__ == "__main__":
    try:
        sys.exit(main())
    except KeyboardInterrupt:
        print("\n취소했습니다")
        sys.exit(1)
