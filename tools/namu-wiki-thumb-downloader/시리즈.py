#!/usr/bin/env python3
"""
templates/시리즈/ 폴더의 시리즈 JSON 하나를 골라 시리즈 템플릿(= 시리즈 상위)과 기본 하위 '{상위명} 기타', 시리즈 하위,
하위의 공식 이미지(target_type = SERIES, 나무위키 대표 사진)를 넣는다. 템플릿(상위) 이름은 JSON의 template이다.

사용법: python3 tools/namu-wiki-thumb-downloader/시리즈.py  (자세한 내용은 같은 폴더의 README.md)
  흐름은 장르_캐릭터.py와 같다(방향키 선택, 스캔, 검토 화면, 저장, 업로드 폴더 복사, SQL 작성, 로컬 DB 실행).
  이미 있는 템플릿(상위), 하위는 건너뛰고 사진은 교체한다.
  url이 빈 시리즈는 문서를 받지 않는다(카드에 '문서 없음', 이름만 넣고 사진은 직접 넣는다).

문서 받기, 후보 점수(캐릭터와 같은 방식), 검토 서버, 변환(make_png: 검토 화면의 자르기 버튼, 기본은 자르지 않음)은 장르_캐릭터.py의 것을 쓴다.
"""
import datetime
import json
import shutil
import subprocess
import sys
import tempfile
import time
import urllib.parse
from pathlib import Path

import 장르_캐릭터 as base

TEMPLATES_DIR = base.TOOLS_DIR / "templates" / "시리즈"
IMAGE_SUB_DIR = "template/thumbnail-image/template-series"


def build_item(item_id, entry):
    item = {"id": item_id, "url": entry["url"], "title": "", "name": entry["name"], "template": entry["group"], "genre": "",
            "file": entry["file"], "status": "new", "candidates": [], "confidence": "none", "error": None}

    # url이 빈 시리즈는 카드에 '문서 없음'으로만 보여 주고 저장 때 이름만 넣는다
    if not entry["url"]:
        item["nameOnly"] = True
        return item

    try:
        page = base.fetch(entry["url"]).decode("utf-8", "ignore")
        title = base.find_title(page)

        if not title:
            raise RuntimeError("문서 제목을 찾지 못했습니다")

        item["title"] = title
        candidates, _ = base.find_candidates(page, title)
        item["candidates"] = candidates or base.find_fallback_candidates(page)

        if item["candidates"]:
            item["confidence"] = "high" if item["candidates"][0]["score"] >= base.HIGH_SCORE else "low"
    except Exception as error:
        item["error"] = str(error)

    return item


def read_input(json_path):
    # {"template": 템플릿과 시리즈 상위 이름, "series": [{"name": 시리즈 하위 이름, "url": 나무위키 주소(빈 값이면 문서 없음), "file": 영문 파일명}]}
    try:
        data = json.loads(json_path.read_text(encoding="utf-8"))
    except Exception as error:
        raise RuntimeError(json_path.name + ": JSON을 읽을 수 없습니다 (" + str(error) + ")")

    group = base.normalize(data.get("template", ""))
    entries = []
    problems = []
    seen = set()

    if not group:
        problems.append("template(시리즈 상위 이름)이 비어 있습니다")

    if not data.get("series"):
        problems.append("series가 비어 있습니다")

    for series in data.get("series") or []:
        name = base.normalize(series.get("name", ""))
        url = urllib.parse.unquote(base.normalize(series.get("url", "")))
        file_name = base.to_slug(series.get("file", ""))

        if not name or not file_name or (url and not url.startswith(base.URL_PREFIX)):
            problems.append((name or "이름 없음") + ": name, 영문 file이 있어야 하고 url은 나무위키 주소이거나 빈 값이어야 합니다")
            continue

        if name == base.DEFAULT_NAME or name == base.default_child_name(group):
            problems.append(name + ": '" + base.DEFAULT_NAME + "', '" + base.default_child_name(group) + "'은 기본 하위라 넣지 않습니다")
            continue

        if base.name_key(name) in seen:
            problems.append(name + ": 두 번 있습니다")
            continue

        seen.add(base.name_key(name))
        entries.append({"group": group, "name": name, "url": url, "file": file_name})

    if problems:
        raise RuntimeError(json_path.name + "\n  " + "\n  ".join(problems))

    return group, entries


def load_db_state():
    # 로컬 DB의 시리즈 템플릿(기타가 아닌 상위) 이름과 시리즈: {(상위 이름 비교값, 이름 비교값): 지금 공식 이미지의 file_path 또는 None}
    templates = set(base.name_key(row[0]) for row in base.run_mysql(
        "SELECT name FROM template_series_group WHERE is_default = 0"))
    series = {}

    for group, name, file_path in base.run_mysql(
            "SELECT g.name, s.name, (SELECT t.file_path FROM thumbnail_image t WHERE t.user_id IS NULL"
            " AND t.target_type = 'SERIES' AND t.target_id = s.series_id LIMIT 1)"
            " FROM template_series s JOIN template_series_group g ON g.series_group_id = s.series_group_id"):
        series[(base.name_key(group), base.name_key(name))] = None if file_path == "NULL" else file_path

    return templates, series


def image_files():
    # templates/시리즈/의 JSON 중 도구 입력용(맨 위에 "series"가 있는 것)만. series.json은 기록용이라 뺀다
    files = []

    for path in sorted(TEMPLATES_DIR.glob("*.json")):
        try:
            if "series" in json.loads(path.read_text(encoding="utf-8")):
                files.append(path)
        except Exception:
            files.append(path)

    return files


def describe_file(json_path, db_templates, db_series):
    # 시작 화면 목록 한 줄
    try:
        group, entries = read_input(json_path)
    except Exception as error:
        return "오류: " + str(error).splitlines()[0] + " (선택하면 자세히 보여 줍니다)"

    state = "기존 템플릿에 추가" if base.name_key(group) in db_templates else "새 템플릿"
    with_image = len([entry for entry in entries if db_series.get((base.name_key(group), base.name_key(entry["name"])))])

    return group + " · 시리즈 " + str(len(entries)) + "개 · " + state + " · 사진 있음 " + str(with_image) + "개"


def write_sql(group, names, images, saved_at):
    # names: 넣을 시리즈 하위 이름, images: [(시리즈 이름, 파일명, 바이트 수)]
    lines = [
        "-- 시리즈 템플릿 데이터 (tools/namu-wiki-thumb-downloader/시리즈.py가 " + saved_at.strftime("%Y-%m-%d %H:%M:%S") + "에 생성)",
        "-- 적용: mysql -uroot --default-character-set=utf8mb4 miku_miku_reservation < 이 파일",
        "-- 여러 번 실행해도 결과가 같다(이미 있는 템플릿(상위), 하위는 건너뛰고 시리즈 이미지는 교체). 설명은 넣지 않는다(NULL).",
        "-- 이미지 파일: {업로드 폴더}/" + IMAGE_SUB_DIR + "/ 아래 " + str(len(images)) + "개 (로컬 " + str(base.UPLOAD_DIR) + ")",
        "",
        "SET NAMES utf8mb4;",
        "",
        "-- ---------------------------------------------------------------- 템플릿(시리즈 상위) " + group,
        "INSERT IGNORE INTO template_series_group (name) VALUES (" + base.sql_text(group) + ");",
        "SET @group_id = (SELECT series_group_id FROM template_series_group WHERE name = " + base.sql_text(group) + ");",
        "INSERT IGNORE INTO template_series (series_group_id, name, is_default) VALUES (@group_id, " + base.sql_text(base.default_child_name(group)) + ", 1);",
        "",
        "-- 시리즈 하위 (상위 아래에 들어가면 곧 템플릿 항목이다)",
        "INSERT IGNORE INTO template_series (series_group_id, name) VALUES",
        ",\n".join("  (@group_id, " + base.sql_text(name) + ")" for name in names) + ";",
    ]

    # 시리즈 공식 이미지는 지우고 다시 넣는다(사진 교체). 여러 번 실행해도 결과가 같다
    for name, file_name, size in images:
        path = IMAGE_SUB_DIR + "/" + file_name
        lines += [
            "",
            "DELETE t FROM thumbnail_image t JOIN template_series s ON s.series_id = t.target_id",
            "WHERE t.user_id IS NULL AND t.target_type = 'SERIES' AND s.series_group_id = @group_id AND s.name = " + base.sql_text(name) + ";",
            "INSERT INTO thumbnail_image (user_id, target_type, target_id, file_path, original_name, file_size)",
            "SELECT NULL, 'SERIES', s.series_id, " + base.sql_text(path) + ", " + base.sql_text(file_name) + ", " + str(size),
            "FROM template_series s",
            "WHERE s.series_group_id = @group_id AND s.name = " + base.sql_text(name) + ";",
        ]

    base.SQL_DIR.mkdir(parents=True, exist_ok=True)
    sql_path = base.SQL_DIR / ("seed-template-series-" + saved_at.strftime("%Y%m%d-%H%M%S") + ".sql")
    sql_path.write_text("\n".join(lines) + "\n", encoding="utf-8")

    return sql_path


class SeriesReviewSession(base.ReviewSession):
    """장르_캐릭터의 검토 상태를 그대로 쓰고 저장만 시리즈용으로 바꾼다"""

    def save(self, choices):
        # choices: [{"id": 문서 번호, "candidate": 후보 번호, "file": 파일명}] 제외한 항목은 보내지 않는다
        results = []
        names = []
        images = []
        taken = set()
        folder = base.UPLOAD_DIR / IMAGE_SUB_DIR
        base.OUTPUT_DIR.mkdir(parents=True, exist_ok=True)
        folder.mkdir(parents=True, exist_ok=True)
        report = {"results": results, "copied": 0, "skipped": 0, "sqlFile": None, "dbOk": False, "dbError": None}

        for choice in choices:
            item = self.items[choice["id"]]
            result = {"name": item["name"], "file": None, "side": 0, "skipped": False, "nameOnly": False, "error": None}

            # 문서가 없으면 이름만, 사진을 받지 못한 기존 시리즈는 지금 사진을 두고 연결만 한다
            if not item["candidates"]:
                result["nameOnly"] = bool(item.get("nameOnly"))
                result["skipped"] = not result["nameOnly"]
                names.append(item["name"])
                results.append(result)
                continue

            try:
                source, data = self.candidate_image(choice["id"], choice["candidate"])
                extension = source.split("?")[0].rsplit(".", 1)[-1].lower()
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
        report["skipped"] = len([r for r in results if r["skipped"]])

        if not names:
            return report

        sql_path = write_sql(self.block["template"], names, images, datetime.datetime.now())
        report["sqlFile"] = str(sql_path.relative_to(base.TOOLS_DIR.parents[1]))

        with sql_path.open("rb") as sql_file:
            executed = subprocess.run(base.MYSQL, stdin=sql_file, capture_output=True)

        report["dbOk"] = executed.returncode == 0
        report["dbError"] = executed.stderr.decode("utf-8", "ignore").strip() or None

        if report["dbOk"]:
            for old in self.old_files:
                (base.UPLOAD_DIR / old).unlink(missing_ok=True)

        return report


def run(json_path, db_templates, db_series):
    group, entries = read_input(json_path)
    state = "기존 템플릿에 추가" if base.name_key(group) in db_templates else "새 템플릿"
    print("템플릿, 시리즈 상위 " + group + " : 시리즈 " + str(len(entries)) + "개, " + state)
    items = []

    for index, entry in enumerate(entries):
        item = build_item(index, entry)
        key = (base.name_key(group), base.name_key(entry["name"]))

        if key in db_series:
            item["oldFile"] = db_series[key]
            item["status"] = "exists-image" if db_series[key] else "exists"

        items.append(item)
        state = "문서 없음" if not entry["url"] else (item["error"] or item["confidence"])
        print("[" + str(index + 1) + "/" + str(len(entries)) + "] " + entry["name"] + " : " + state)

        if entry["url"]:
            time.sleep(base.REQUEST_INTERVAL_SECONDS)

    # 검토 화면 머리줄 (unit, counter로 "시리즈 N개"라고 쓴다)
    block = {"template": group}
    info = {"template": group, "genre": "", "count": len(entries), "unit": "시리즈", "counter": "개",
            "status": "exists" if base.name_key(group) in db_templates else "new"}
    work_dir = Path(tempfile.mkdtemp())

    try:
        session = SeriesReviewSession(block, info, items, work_dir)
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
        db_templates, db_series = load_db_state()
        files = image_files()

        if not files:
            raise RuntimeError(str(TEMPLATES_DIR) + " 에 시리즈 JSON 파일이 없습니다")

        index = base.pick_file(files, [describe_file(path, db_templates, db_series) for path in files])
    except Exception as error:
        print("시작할 수 없습니다\n" + str(error))
        return 1

    if index is None:
        print("고르지 않고 종료했습니다")
        return 0

    try:
        run(files[index], db_templates, db_series)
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
