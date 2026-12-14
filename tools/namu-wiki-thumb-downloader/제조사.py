#!/usr/bin/env python3
"""
templates/제조사/ 폴더의 제조사 템플릿 JSON 하나를 골라 나무위키 문서마다 대표 이미지(로고)를 고르고, 저장하면 로컬에 넣는다.

사용법: python3 tools/namu-wiki-thumb-downloader/제조사.py  (자세한 내용은 같은 폴더의 README.md)
  흐름은 장르_캐릭터.py와 같다(방향키 선택, 스캔, 검토 화면, 저장, 업로드 폴더 복사, SQL 작성, 로컬 DB 실행).
  다른 점: 저장 대상이 maker_group / maker / template_maker_map / MAKER 이미지이고, url이 빈 제조사는 스캔하지 않고 이름만 넣는다.
  groups의 묶음 하나가 상위(maker_group) 하나이고, 같은 이름의 묶음 템플릿도 만든다. 제조사는 묶음 하나에만 들어간다.

  로고는 대부분 가로로 긴 SVG라서 후보 찾기만 따로 하고(사진 설명에 '로고'가 있는 사진), 변환은 자르지 않는 크롬 방식(make_contain_png)만 쓴다.

문서 받기, 검토 서버, 저장 흐름은 장르_캐릭터.py의 것을 그대로 쓴다.
"""
import datetime
import html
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

TEMPLATES_DIR = base.TOOLS_DIR / "templates" / "제조사"
IMAGE_SUB_DIR = "template/thumbnail-image/template-maker"
LOGO_TITLE_SCORE = 10
LOGO_SCORE = 5


def find_logo_candidates(page, title):
    # 사진 설명(alt)에 '로고'가 있는 사진. 문서 제목까지 있으면 높은 점수, 문서에서 앞에 나올수록 높다
    core_title = base.name_key(re.sub(r"\(.*?\)", "", title))
    candidates = {}
    order = 0

    for match in re.finditer(r"<img[^>]*data-src='([^']+)'[^>]*>", page):
        alt_match = re.search(r"alt='([^']*)'", match.group(0))
        alt = html.unescape(alt_match.group(1)) if alt_match else ""

        if "로고" not in alt:
            continue

        source = match.group(1)
        source = "https:" + source if source.startswith("//") else source
        score = (LOGO_TITLE_SCORE if core_title in base.name_key(alt) else LOGO_SCORE) - order
        order += 1

        if score > 0:
            base.add_candidate(candidates, {"source": source, "alt": alt, "side": base.placeholder_side(match.group(0))}, score, "로고")

    og = base.find_og_image(page)

    if og:
        base.add_candidate(candidates, {"source": og, "alt": "문서 대표 이미지", "side": 0}, 1, "문서 대표")

    return sorted(candidates.values(), key=lambda candidate: -candidate["score"])[:base.MAX_CANDIDATES]


def file_slug(name, item_id):
    # 파일명은 JSON 이름의 괄호 안 영문에서 만든다 (예: 세가(SEGA) -> sega)
    match = re.search(r"\(([^)]*)\)", name)
    slug = base.to_slug(match.group(1)) if match else ""

    return slug or "maker-{:03d}".format(item_id + 1)


def build_item(item_id, entry):
    item = {"id": item_id, "url": entry["url"], "title": "", "name": entry["name"], "template": entry["template"], "genre": "",
            "file": file_slug(entry["name"], item_id), "status": "new", "candidates": [], "confidence": "none", "error": None}

    try:
        page = base.fetch(entry["url"]).decode("utf-8", "ignore")
        title = base.find_title(page)

        if not title:
            raise RuntimeError("문서 제목을 찾지 못했습니다")

        item["title"] = title
        # '로고' 설명이 붙은 사진이 없으면(외부 이미지 로고 등) 문서 앞쪽 사진을 확신 낮음 후보로 올린다
        item["candidates"] = find_logo_candidates(page, title) or base.find_fallback_candidates(page)

        if item["candidates"]:
            item["confidence"] = "high" if item["candidates"][0]["score"] >= LOGO_TITLE_SCORE else "low"
    except Exception as error:
        item["error"] = str(error)

    return item


def read_input(json_path):
    # {"template": 이름, "makers": [{"name": 이름, "url": 나무위키 주소 또는 ""}], "groups": [{"template": 상위 이름, "makers": [이름]}]}
    try:
        data = json.loads(json_path.read_text(encoding="utf-8"))
    except Exception as error:
        raise RuntimeError(json_path.name + ": JSON을 읽을 수 없습니다 (" + str(error) + ")")

    if not isinstance(data, dict):
        raise RuntimeError(json_path.name + ": 템플릿 하나({ ... })여야 합니다")

    template = base.normalize(data.get("template", ""))
    makers = data.get("makers") or []
    entries = []
    problems = []
    seen = set()

    if not template:
        problems.append("template이 비어 있습니다")

    if not makers:
        problems.append("makers가 비어 있습니다")

    for maker in makers:
        name = base.normalize(maker.get("name", ""))
        url = urllib.parse.unquote(base.normalize(maker.get("url", "")))

        if not name or name == base.DEFAULT_NAME:
            problems.append("이름이 비어 있거나 '" + base.DEFAULT_NAME + "'인 제조사가 있습니다")
            continue

        if url and not url.startswith(base.URL_PREFIX):
            problems.append(name + ": 나무위키 주소(" + base.URL_PREFIX + "...)가 아닙니다")
            continue

        if base.name_key(name) in seen:
            problems.append(name + ": 두 번 있습니다")
            continue

        seen.add(base.name_key(name))
        entries.append({"template": template, "genre": "", "name": name, "url": url})

    # 묶음: {"template": 상위 이름, "makers": [위 makers의 이름]}. 묶음 하나가 상위(maker_group) 하나이고, 같은 이름의 묶음 템플릿도 만든다
    groups = []
    owner = {}

    for group in data.get("groups") or []:
        group_template = base.normalize(group.get("template", ""))
        group_names = [base.normalize(name) for name in group.get("makers") or []]

        if not group_template or group_template == template or group_template == base.DEFAULT_NAME:
            problems.append("묶음 이름이 비어 있거나 전체 템플릿, '" + base.DEFAULT_NAME + "'과 같습니다")
            continue

        if base.name_key(base.default_child_name(group_template)) in [base.name_key(name) for name in group_names]:
            problems.append(group_template + ": '" + base.default_child_name(group_template) + "'은 자동으로 만드는 기본 하위라 적지 않습니다")
            continue

        missing = [name for name in group_names if base.name_key(name) not in seen]

        if not group_names or missing:
            problems.append(group_template + ": makers에 없는 제조사 " + ", ".join(missing) if missing else group_template + ": 제조사가 비어 있습니다")
            continue

        # 제조사는 상위 하나에만 속한다
        for name in group_names:
            if base.name_key(name) in owner:
                problems.append(name + ": 묶음 " + owner[base.name_key(name)] + ", " + group_template + "에 같이 있습니다(하나만)")
            owner[base.name_key(name)] = group_template

        groups.append({"template": group_template, "makers": group_names})

    unassigned = [entry["name"] for entry in entries if base.name_key(entry["name"]) not in owner]

    if unassigned:
        problems.append("묶음에 없는 제조사 " + ", ".join(unassigned))

    if problems:
        raise RuntimeError(json_path.name + "\n  " + "\n  ".join(problems))

    return {"template": template, "groups": groups}, entries


def load_db_state():
    # 로컬 DB에 이미 있는 제조사 템플릿과 제조사(공식 이미지 유무)
    templates = set(base.name_key(row[0]) for row in base.run_mysql(
        "SELECT name FROM template WHERE template_type = 'MAKER'"))
    makers = {}

    # 제조사 값: 지금 공식 이미지의 file_path (없으면 None)
    for name, file_path in base.run_mysql(
            "SELECT m.name, (SELECT t.file_path FROM thumbnail_image t WHERE t.user_id IS NULL"
            " AND t.target_type = 'MAKER' AND t.target_id = m.maker_id LIMIT 1) FROM maker m"):
        makers[base.name_key(name)] = None if file_path == "NULL" else file_path

    return templates, makers


def template_info(block, count, db_templates):
    # 검토 화면 머리줄에 쓰는 값 (unit, counter로 "제조사 N개"라고 쓴다)
    return {"template": block["template"], "genre": "", "count": count, "unit": "제조사", "counter": "개",
            "status": "exists" if base.name_key(block["template"]) in db_templates else "new"}


def describe_file(json_path, db_templates):
    # 시작 화면 목록 한 줄
    try:
        block, entries = read_input(json_path)
    except Exception as error:
        return None, "오류: " + str(error).splitlines()[0] + " (선택하면 자세히 보여 줍니다)"

    info = template_info(block, len(entries), db_templates)
    state = "새 템플릿" if info["status"] == "new" else "기존 템플릿에 추가"

    return block, block["template"] + " · 제조사 " + str(len(entries)) + "개 · 묶음 템플릿 " + str(len(block["groups"])) + "개 · " + state


def write_sql(template, groups, names, images, saved_at):
    # images: [(이름, 파일명, 바이트 수)]
    lines = [
        "-- 제조사 템플릿 데이터 (tools/namu-wiki-thumb-downloader/제조사.py가 " + saved_at.strftime("%Y-%m-%d %H:%M:%S") + "에 생성)",
        "-- 적용: mysql -uroot --default-character-set=utf8mb4 miku_miku_reservation < 이 파일",
        "-- 여러 번 실행해도 결과가 같다(이미 있는 템플릿, 제조사, 연결은 건너뛰고 제조사 이미지는 교체). 설명은 넣지 않는다(NULL).",
        "-- 이미지 파일: {업로드 폴더}/" + IMAGE_SUB_DIR + "/ 아래 " + str(len(images)) + "개 (로컬 " + str(base.UPLOAD_DIR) + ")",
        "",
        "SET NAMES utf8mb4;",
        "",
        "-- ---------------------------------------------------------------- 템플릿 " + template,
        "INSERT IGNORE INTO template (template_type, name) VALUES ('MAKER', " + base.sql_text(template) + ");",
        "SET @template_id = (SELECT template_id FROM template WHERE template_type = 'MAKER' AND name = " + base.sql_text(template) + ");",
    ]

    # 상위마다: 상위와 기본 하위 기타, 하위, 전체 템플릿 연결, 같은 이름의 묶음 템플릿과 연결
    # 묶음 템플릿은 DB에 있는 하위만 연결된다(이번에 제외해서 아직 없는 제조사는 다음 저장 때 연결)
    for group in groups:
        group_names = [name for name in group["makers"] if base.name_key(name) in set(base.name_key(n) for n in names)]
        lines += [
            "",
            "-- ---------------------------------------------------------------- 상위 " + group["template"],
            "INSERT IGNORE INTO maker_group (name) VALUES (" + base.sql_text(group["template"]) + ");",
            "SET @group_id = (SELECT maker_group_id FROM maker_group WHERE name = " + base.sql_text(group["template"]) + ");",
            "INSERT IGNORE INTO maker (maker_group_id, name, is_default) VALUES (@group_id, " + base.sql_text(base.default_child_name(group["template"])) + ", 1);",
        ]

        if group_names:
            lines += [
                "INSERT IGNORE INTO maker (maker_group_id, name) VALUES",
                ",\n".join("  (@group_id, " + base.sql_text(name) + ")" for name in group_names) + ";",
                "INSERT IGNORE INTO template_maker_map (template_id, maker_id)",
                "SELECT @template_id, maker_id",
                "FROM maker",
                "WHERE maker_group_id = @group_id AND name IN (" + ", ".join(base.sql_text(name) for name in group_names) + ");",
            ]

        lines += [
            "INSERT IGNORE INTO template (template_type, name) VALUES ('MAKER', " + base.sql_text(group["template"]) + ");",
            "INSERT IGNORE INTO template_maker_map (template_id, maker_id)",
            "SELECT t.template_id, m.maker_id",
            "FROM template t JOIN maker m ON m.maker_group_id = @group_id AND m.name IN (" + ", ".join(base.sql_text(name) for name in group["makers"]) + ")",
            "WHERE t.template_type = 'MAKER' AND t.name = " + base.sql_text(group["template"]) + ";",
        ]

    # 제조사 공식 이미지는 지우고 다시 넣는다(사진 교체). 여러 번 실행해도 결과가 같다
    for name, file_name, size in images:
        path = IMAGE_SUB_DIR + "/" + file_name
        lines += [
            "",
            "DELETE t FROM thumbnail_image t JOIN maker m ON m.maker_id = t.target_id",
            "WHERE t.user_id IS NULL AND t.target_type = 'MAKER' AND m.name = " + base.sql_text(name) + ";",
            "INSERT INTO thumbnail_image (user_id, target_type, target_id, file_path, original_name, file_size)",
            "SELECT NULL, 'MAKER', m.maker_id, " + base.sql_text(path) + ", " + base.sql_text(file_name) + ", " + str(size),
            "FROM maker m",
            "WHERE m.name = " + base.sql_text(name) + ";",
        ]

    base.SQL_DIR.mkdir(parents=True, exist_ok=True)
    sql_path = base.SQL_DIR / ("seed-template-maker-" + saved_at.strftime("%Y%m%d-%H%M%S") + ".sql")
    sql_path.write_text("\n".join(lines) + "\n", encoding="utf-8")

    return sql_path


class MakerReviewSession(base.ReviewSession):
    """장르_캐릭터의 검토 상태를 그대로 쓰고 저장만 제조사용으로 바꾼다"""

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

        for choice in choices:
            item = self.items[choice["id"]]
            result = {"name": item["name"], "file": None, "side": 0, "skipped": False, "nameOnly": False, "error": None}

            # 문서가 없는 제조사는 이름만 넣는다(사진은 따로)
            if item.get("nameOnly"):
                result["nameOnly"] = True
                names.append(item["name"])
                results.append(result)
                continue

            # 사진을 받지 못한 제조사 중 이미지가 이미 있는 제조사는 지금 사진을 두고 템플릿 연결만 한다
            if item["status"] == "exists-image" and not item["candidates"]:
                result["skipped"] = True
                names.append(item["name"])
                results.append(result)
                continue

            try:
                source, data = self.candidate_image(choice["id"], choice["candidate"])
                extension = source.rsplit(".", 1)[-1].lower()
                source_path = self.work_dir / ("source-" + str(choice["id"]) + "." + extension)
                source_path.write_bytes(data)
                old = item.get("oldFile")
                own = old.rsplit("/", 1)[-1] if old else None
                name = base.unique_upload_name(IMAGE_SUB_DIR, base.to_slug(choice.get("file", "")) or "maker-{:03d}".format(choice["id"] + 1), taken, own)
                output_path = base.OUTPUT_DIR / (name + ".png")
                side = base.make_contain_png(source_path, output_path, self.work_dir)
                upload_path = folder / output_path.name
                shutil.copyfile(output_path, upload_path)
                taken.add(name)
                images.append((item["name"], output_path.name, upload_path.stat().st_size))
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

        sql_path = write_sql(self.block["template"], self.block["groups"], names, images, datetime.datetime.now())
        report["sqlFile"] = str(sql_path.relative_to(base.TOOLS_DIR.parents[1]))

        with sql_path.open("rb") as sql_file:
            executed = subprocess.run(base.MYSQL, stdin=sql_file, capture_output=True)

        report["dbOk"] = executed.returncode == 0
        report["dbError"] = executed.stderr.decode("utf-8", "ignore").strip() or None

        if report["dbOk"]:
            for old in self.old_files:
                (base.UPLOAD_DIR / old).unlink(missing_ok=True)

        return report


def name_only_item(item_id, entry):
    # 나무위키 문서가 없는 제조사: 스캔하지 않고 이름만 넣는다
    return {"id": item_id, "url": "", "title": "", "name": entry["name"], "template": entry["template"], "genre": "",
            "file": "", "status": "new", "candidates": [], "confidence": "none", "error": None, "nameOnly": True}


def choose_file(db_templates):
    files = sorted(TEMPLATES_DIR.glob("*.json"))

    if not files:
        raise RuntimeError(str(TEMPLATES_DIR) + " 에 JSON 파일이 없습니다")

    lines = [describe_file(path, db_templates)[1] for path in files]

    return base.pick_file(files, lines)


def run(json_path, db_templates, db_makers):
    block, entries = read_input(json_path)
    info = template_info(block, len(entries), db_templates)
    state = "새 템플릿" if info["status"] == "new" else "기존 템플릿에 추가"
    print("템플릿 " + block["template"] + " : 제조사 " + str(len(entries)) + "개, " + state)
    items = []

    for index, entry in enumerate(entries):
        scanned = bool(entry["url"])
        item = build_item(index, entry) if scanned else name_only_item(index, entry)
        key = base.name_key(entry["name"])

        if key in db_makers:
            item["oldFile"] = db_makers[key]
            item["status"] = "exists-image" if db_makers[key] else "exists"

        items.append(item)
        state = "문서 없음 (이름만)" if not scanned else (item["error"] if item["error"] else item["confidence"])
        print("[" + str(index + 1) + "/" + str(len(entries)) + "] " + entry["name"] + " : " + state)

        if scanned:
            time.sleep(base.REQUEST_INTERVAL_SECONDS)

    work_dir = Path(tempfile.mkdtemp())

    try:
        session = MakerReviewSession(block, info, items, work_dir)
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
    print("업로드 폴더에 복사: " + str(report["copied"]) + "개 (이름만 " + str(len(name_only)) + "개, 실패 " + str(len(failed)) + "개)")

    for result in failed:
        print("  실패 " + result["name"] + " : " + result["error"])

    if report["sqlFile"]:
        print("SQL 파일: " + report["sqlFile"])
        print("로컬 DB 실행: " + ("성공" if report["dbOk"] else "실패\n" + str(report["dbError"])))


def main():
    try:
        db_templates, db_makers = load_db_state()
        index = choose_file(db_templates)
    except Exception as error:
        print("시작할 수 없습니다\n" + str(error))
        return 1

    if index is None:
        print("고르지 않고 종료했습니다")
        return 0

    json_path = sorted(TEMPLATES_DIR.glob("*.json"))[index]

    try:
        run(json_path, db_templates, db_makers)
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
