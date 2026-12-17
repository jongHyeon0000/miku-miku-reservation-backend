#!/usr/bin/env python3
"""
templates/템플릿/ 폴더의 JSON 하나를 골라 템플릿(= 종류별 상위, template_xxx_group)의 공식 이미지(target_type = XXX_GROUP)를 나무위키 로고로 넣는다.

사용법: python3 tools/namu-wiki-thumb-downloader/템플릿.py  (자세한 내용은 같은 폴더의 README.md)
  흐름은 제조사.py와 같다(방향키 선택, 스캔, 검토 화면, 저장, 업로드 폴더 복사, SQL 작성, 로컬 DB 실행).
  다른 점: 분류 데이터는 만들지 않고, 로컬 DB에 이미 있는 템플릿에 사진만 넣는다(없는 템플릿은 오류).

문서 받기, 검토 서버는 장르_캐릭터.py의 것을, 변환(make_png: 검토 화면의 자르기 버튼, 기본은 자르지 않음)도 그대로 쓴다.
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

TEMPLATES_DIR = base.TOOLS_DIR / "templates" / "템플릿"
IMAGE_SUB_DIR = "template/thumbnail-image/template"
TEMPLATE_TYPES = ("CHARACTER", "SERIES", "SHOP", "PRODUCT_TYPE", "MAKER")
# 종류마다 템플릿(상위) 테이블, PK, 공식 이미지의 target_type
GROUP_TABLES = {
    "CHARACTER": ("template_character_group", "character_group_id", "CHARACTER_GROUP"),
    "SERIES": ("template_series_group", "series_group_id", "SERIES_GROUP"),
    "SHOP": ("template_shop_group", "shop_group_id", "SHOP_GROUP"),
    "PRODUCT_TYPE": ("template_product_type_group", "product_type_group_id", "PRODUCT_TYPE_GROUP"),
    "MAKER": ("template_maker_group", "maker_group_id", "MAKER_GROUP"),
}
EXACT_SCORE = 20
TITLE_SCORE = 10
LOGO_SCORE = 5


def title_keys(name, title):
    # 사진 설명과 비교할 이름: 템플릿 이름의 괄호 밖, 괄호 안, 문서 제목 (예: 홀로라이브(hololive) -> 홀로라이브, hololive)
    keys = [re.sub(r"\(.*?\)", "", name)] + re.findall(r"\(([^)]*)\)", name) + [re.sub(r"\(.*?\)", "", title)]

    return [key for key in set(base.name_key(key) for key in keys) if key]


def find_logo_candidates(page, name, title):
    # 사진 설명(alt)에 '로고'가 있거나 설명이 이름 그대로인 사진. '{이름} 로고' 또는 이름 그대로면 가장 높고, 문서에서 앞에 나올수록 높다
    keys = title_keys(name, title)
    candidates = {}
    order = 0

    for match in re.finditer(r"<img[^>]*data-src='([^']+)'[^>]*>", page):
        alt_match = re.search(r"alt='([^']*)'", match.group(0))
        alt = html.unescape(alt_match.group(1)) if alt_match else ""
        alt_key = base.name_key(alt)
        exact = any(alt_key in (key, key + " 로고") for key in keys)

        if "로고" not in alt and not exact:
            continue

        source = match.group(1)
        source = "https:" + source if source.startswith("//") else source
        score = (EXACT_SCORE if exact else TITLE_SCORE if any(key in alt_key for key in keys) else LOGO_SCORE) - order
        order += 1

        if score > 0:
            base.add_candidate(candidates, {"source": source, "alt": alt, "side": base.placeholder_side(match.group(0))}, score, "로고")

    og = base.find_og_image(page)

    if og:
        base.add_candidate(candidates, {"source": og, "alt": "문서 대표 이미지", "side": 0}, 1, "문서 대표")

    return sorted(candidates.values(), key=lambda candidate: -candidate["score"])[:base.MAX_CANDIDATES]


def build_item(item_id, entry):
    item = {"id": item_id, "url": entry["url"], "title": "", "name": entry["name"], "template": entry["name"], "genre": "",
            "file": entry["file"], "status": "exists", "candidates": [], "confidence": "none", "error": None}

    try:
        page = base.fetch(entry["url"]).decode("utf-8", "ignore")
        title = base.find_title(page)

        if not title:
            raise RuntimeError("문서 제목을 찾지 못했습니다")

        item["title"] = title
        item["candidates"] = find_logo_candidates(page, entry["name"], title) or base.find_fallback_candidates(page)

        if item["candidates"]:
            item["confidence"] = "high" if item["candidates"][0]["score"] >= TITLE_SCORE else "low"
    except Exception as error:
        item["error"] = str(error)

    return item


def read_input(json_path, db_templates):
    # {"templateType": CHARACTER 등, "templates": [{"name": DB의 템플릿 이름, "url": 나무위키 주소, "file": 영문 파일명}]}
    try:
        data = json.loads(json_path.read_text(encoding="utf-8"))
    except Exception as error:
        raise RuntimeError(json_path.name + ": JSON을 읽을 수 없습니다 (" + str(error) + ")")

    template_type = base.normalize(data.get("templateType", ""))
    entries = []
    problems = []
    seen = set()

    if template_type not in TEMPLATE_TYPES:
        problems.append("templateType은 " + ", ".join(TEMPLATE_TYPES) + " 중 하나여야 합니다")

    if not data.get("templates"):
        problems.append("templates가 비어 있습니다")

    for template in data.get("templates") or []:
        name = base.normalize(template.get("name", ""))
        url = urllib.parse.unquote(base.normalize(template.get("url", "")))
        file_name = base.to_slug(template.get("file", ""))

        if not name or not url.startswith(base.URL_PREFIX) or not file_name:
            problems.append((name or "이름 없음") + ": name, 나무위키 url, 영문 file이 모두 있어야 합니다")
            continue

        if (template_type, base.name_key(name)) not in db_templates:
            problems.append(name + ": 로컬 DB에 없는 " + template_type + " 템플릿입니다")
            continue

        if base.name_key(name) in seen:
            problems.append(name + ": 두 번 있습니다")
            continue

        seen.add(base.name_key(name))
        entries.append({"name": name, "url": url, "file": file_name})

    if problems:
        raise RuntimeError(json_path.name + "\n  " + "\n  ".join(problems))

    return template_type, entries


def load_db_state():
    # 로컬 DB의 템플릿(기타가 아닌 상위): {(종류, 이름 비교값): 지금 공식 이미지의 file_path 또는 None}
    templates = {}
    queries = []

    for template_type, (table, pk, target_type) in GROUP_TABLES.items():
        queries.append("SELECT '" + template_type + "', g.name, (SELECT t.file_path FROM thumbnail_image t WHERE t.user_id IS NULL"
                       " AND t.target_type = '" + target_type + "' AND t.target_id = g." + pk + " LIMIT 1)"
                       " FROM " + table + " g WHERE g.is_default = 0")

    for template_type, name, file_path in base.run_mysql(" UNION ALL ".join(queries)):
        templates[(template_type, base.name_key(name))] = None if file_path == "NULL" else file_path

    return templates


def describe_file(json_path, db_templates):
    # 시작 화면 목록 한 줄
    try:
        template_type, entries = read_input(json_path, db_templates)
    except Exception as error:
        return "오류: " + str(error).splitlines()[0] + " (선택하면 자세히 보여 줍니다)"

    with_image = len([entry for entry in entries if db_templates[(template_type, base.name_key(entry["name"]))]])

    return template_type + " 템플릿 " + str(len(entries)) + "개 · 사진 있음 " + str(with_image) + "개"


def write_sql(template_type, images, saved_at):
    # images: [(템플릿 이름, 파일명, 바이트 수)]
    lines = [
        "-- 템플릿(상위) 공식 이미지 (tools/namu-wiki-thumb-downloader/템플릿.py가 " + saved_at.strftime("%Y-%m-%d %H:%M:%S") + "에 생성)",
        "-- 적용: mysql -uroot --default-character-set=utf8mb4 miku_miku_reservation < 이 파일",
        "-- 여러 번 실행해도 결과가 같다(이미지는 지우고 다시 넣는다). 템플릿이 없으면 아무것도 넣지 않는다.",
        "-- 이미지 파일: {업로드 폴더}/" + IMAGE_SUB_DIR + "/ 아래 " + str(len(images)) + "개 (로컬 " + str(base.UPLOAD_DIR) + ")",
        "",
        "SET NAMES utf8mb4;",
    ]

    table, pk, target_type = GROUP_TABLES[template_type]

    for name, file_name, size in images:
        path = IMAGE_SUB_DIR + "/" + file_name
        lines += [
            "",
            "-- " + name,
            "SET @target_id = (SELECT " + pk + " FROM " + table + " WHERE is_default = 0 AND name = " + base.sql_text(name) + ");",
            "DELETE FROM thumbnail_image WHERE user_id IS NULL AND target_type = '" + target_type + "' AND target_id = @target_id;",
            "INSERT INTO thumbnail_image (user_id, target_type, target_id, file_path, original_name, file_size)",
            "SELECT NULL, '" + target_type + "', @target_id, " + base.sql_text(path) + ", " + base.sql_text(file_name) + ", " + str(size),
            "FROM DUAL WHERE @target_id IS NOT NULL;",
        ]

    base.SQL_DIR.mkdir(parents=True, exist_ok=True)
    sql_path = base.SQL_DIR / ("seed-template-image-" + saved_at.strftime("%Y%m%d-%H%M%S") + ".sql")
    sql_path.write_text("\n".join(lines) + "\n", encoding="utf-8")

    return sql_path


class TemplateReviewSession(base.ReviewSession):
    """장르_캐릭터의 검토 상태를 그대로 쓰고 저장만 템플릿 이미지용으로 바꾼다"""

    def save(self, choices):
        # choices: [{"id": 문서 번호, "candidate": 후보 번호, "file": 파일명}] 제외한 항목은 보내지 않는다
        results = []
        images = []
        taken = set()
        folder = base.UPLOAD_DIR / IMAGE_SUB_DIR
        base.OUTPUT_DIR.mkdir(parents=True, exist_ok=True)
        folder.mkdir(parents=True, exist_ok=True)
        report = {"results": results, "copied": 0, "skipped": 0, "sqlFile": None, "dbOk": False, "dbError": None}

        for choice in choices:
            item = self.items[choice["id"]]
            result = {"name": item["name"], "file": None, "side": 0, "skipped": False, "nameOnly": False, "error": None}

            # 사진을 받지 못했으면 지금 사진을 그대로 둔다
            if not item["candidates"]:
                result["skipped"] = True
                results.append(result)
                continue

            try:
                source, data = self.candidate_image(choice["id"], choice["candidate"])
                extension = source.rsplit(".", 1)[-1].lower()
                source_path = self.work_dir / ("source-" + str(choice["id"]) + "." + extension)
                source_path.write_bytes(data)
                old = item.get("oldFile")
                own = old.rsplit("/", 1)[-1] if old else None
                name = base.unique_upload_name(IMAGE_SUB_DIR, base.to_slug(choice.get("file", "")) or item["file"], taken, own)
                output_path = base.OUTPUT_DIR / (name + ".png")
                side = base.make_png(source_path, output_path, self.work_dir, choice.get("crop"))
                upload_path = folder / output_path.name
                shutil.copyfile(output_path, upload_path)
                taken.add(name)
                images.append((item["name"], output_path.name, upload_path.stat().st_size))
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
        report["skipped"] = len([r for r in results if r["skipped"]])

        if not images:
            return report

        sql_path = write_sql(self.block["templateType"], images, datetime.datetime.now())
        report["sqlFile"] = str(sql_path.relative_to(base.TOOLS_DIR.parents[1]))

        with sql_path.open("rb") as sql_file:
            executed = subprocess.run(base.MYSQL, stdin=sql_file, capture_output=True)

        report["dbOk"] = executed.returncode == 0
        report["dbError"] = executed.stderr.decode("utf-8", "ignore").strip() or None

        if report["dbOk"]:
            for old in self.old_files:
                (base.UPLOAD_DIR / old).unlink(missing_ok=True)

        return report


def run(json_path, db_templates):
    template_type, entries = read_input(json_path, db_templates)
    print(template_type + " 템플릿 사진 : " + str(len(entries)) + "개")
    items = []

    for index, entry in enumerate(entries):
        item = build_item(index, entry)
        old = db_templates[(template_type, base.name_key(entry["name"]))]

        if old:
            item["oldFile"] = old
            item["status"] = "exists-image"

        items.append(item)
        print("[" + str(index + 1) + "/" + str(len(entries)) + "] " + entry["name"] + " : " + (item["error"] or item["confidence"]))
        time.sleep(base.REQUEST_INTERVAL_SECONDS)

    # 검토 화면 머리줄 (unit, counter로 "템플릿 N개"라고 쓴다)
    block = {"template": "템플릿 사진 (" + template_type + ")", "templateType": template_type}
    info = {"template": block["template"], "genre": "", "count": len(entries), "unit": "템플릿", "counter": "개", "status": "exists"}
    work_dir = Path(tempfile.mkdtemp())

    try:
        session = TemplateReviewSession(block, info, items, work_dir)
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
    print("저장했습니다 -> " + str(base.OUTPUT_DIR))
    print("업로드 폴더에 복사: " + str(report["copied"]) + "개 (건너뜀 " + str(report["skipped"]) + "개, 실패 " + str(len(failed)) + "개)")

    for result in failed:
        print("  실패 " + result["name"] + " : " + result["error"])

    if report["sqlFile"]:
        print("SQL 파일: " + report["sqlFile"])
        print("로컬 DB 실행: " + ("성공" if report["dbOk"] else "실패\n" + str(report["dbError"])))


def main():
    try:
        db_templates = load_db_state()
        files = sorted(TEMPLATES_DIR.glob("*.json"))

        if not files:
            raise RuntimeError(str(TEMPLATES_DIR) + " 에 JSON 파일이 없습니다")

        index = base.pick_file(files, [describe_file(path, db_templates) for path in files])
    except Exception as error:
        print("시작할 수 없습니다\n" + str(error))
        return 1

    if index is None:
        print("고르지 않고 종료했습니다")
        return 0

    try:
        run(files[index], db_templates)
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
