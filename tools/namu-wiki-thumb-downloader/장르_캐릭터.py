#!/usr/bin/env python3
"""
templates/장르_캐릭터/ 폴더의 장르/캐릭터 템플릿 JSON 하나를 골라 나무위키 문서마다 대표 이미지를 고르고, 저장하면 로컬에 넣는다.

사용법: python3 tools/namu-wiki-thumb-downloader/장르_캐릭터.py  (자세한 내용은 같은 폴더의 README.md)
  1) 시작 화면에서 방향키로 JSON 하나를 고르면, 그 템플릿의 캐릭터 문서를 모두 받아 후보 사진을 점수로 고른다.
  2) 브라우저로 검토 화면(review.html)을 연다. 틀린 사진은 다른 후보로 바꾸거나 제외하고 저장을 누른다.
  3) 저장하면 output/에 1:1 PNG를 만들고, 로컬 업로드 폴더에 복사하고, doc/database/dml/에 SQL을 쓰고, 로컬 DB에 실행한다.

표준 라이브러리, 맥 내장 sips, mysql 명령만 쓴다.
"""
import base64
import curses
import html
import json
import locale
import re
import shutil
import subprocess
import sys
import tempfile
import threading
import time
import datetime
import urllib.parse
import urllib.request
import webbrowser
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

TOOLS_DIR = Path(__file__).resolve().parent
OUTPUT_DIR = TOOLS_DIR / "output"
REVIEW_PAGE = TOOLS_DIR / "review.html"
TEMPLATES_DIR = TOOLS_DIR / "templates" / "장르_캐릭터"
SQL_DIR = TOOLS_DIR.parents[1] / "doc" / "database" / "dml"
UPLOAD_DIR = Path.home() / "dev-tools" / "dev-resource" / "miku-miku-reservation" / "uploads"
IMAGE_SUB_DIR = "template/thumbnail-image/template-character"
MYSQL = ["mysql", "-uroot", "--default-character-set=utf8mb4", "miku_miku_reservation"]
DEFAULT_NAME = "기타"
USER_AGENT = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 Chrome/120 Safari/537.36"
REQUEST_INTERVAL_SECONDS = 1.5
IMAGE_DOWNLOAD_PARALLEL = 4
PORT_START = 8765
PORT_TRIES = 20
MAX_SIDE = 1024
MIN_IMAGE_SIDE = 200
MAX_TABLE_IMAGES = 8
MAX_CANDIDATES = 5
TITLE_WINDOW = 400
ENGLISH_WINDOW = 120
HIGH_SCORE = 8
PROFILE_ALT_SCORE = 9
FALLBACK_SCORE = 3
FALLBACK_SKIP_ALT = re.compile(r"아이콘|국기|깃발|로고|CC-|icon|flag|logo", re.IGNORECASE)
CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
CONTAIN_FILL_PERCENT = 90
ENGLISH_NAME = re.compile(r"[A-Z][A-Za-z']+(?: [A-Z][A-Za-z']+){0,3}")
INFOBOX_LABELS = re.compile(r"본명|출생|생일|성우|종족|소속|국적|성별|신장|키|나이|데뷔|제작|출신|분류|모델|이명|별명|직업|능력|이름|활동|팬덤|구독자|혈액형|취미")
URL_PREFIX = "https://namu.wiki/w/"
CONTENT_TYPES = {"webp": "image/webp", "png": "image/png", "jpg": "image/jpeg", "jpeg": "image/jpeg", "gif": "image/gif", "svg": "image/svg+xml"}


def fetch(url, referer=None):
    headers = {"User-Agent": USER_AGENT}

    if referer:
        headers["Referer"] = referer

    # 한글, 공백이 풀린 주소도 받을 수 있게 다시 인코딩한다 (이미 인코딩된 %XX는 그대로 둔다)
    request = urllib.request.Request(urllib.parse.quote(url, safe=":/%?=&#"), headers=headers)

    with urllib.request.urlopen(request, timeout=30) as response:
        return response.read()


def find_title(page):
    match = re.search(r"<title>(.*?)</title>", page)

    if not match:
        return None

    return html.unescape(match.group(1)).replace(" - 나무위키", "").strip()


def to_slug(text):
    return re.sub(r"[^a-z0-9]+", "-", text.lower()).strip("-")


def placeholder_side(tag):
    # 지연 로딩 자리표시 svg의 width, height로 원본 크기를 알아낸다
    match = re.search(r"src='data:image/svg\+xml;base64,([^']+)'", tag)

    if not match:
        return 0

    svg = base64.b64decode(match.group(1)).decode("utf-8", "ignore")
    width = re.search(r'width="(\d+)"', svg)
    height = re.search(r'height="(\d+)"', svg)

    if not width or not height:
        return 0

    return min(int(width.group(1)), int(height.group(1)))


def find_tables(page):
    # 표 안에 표가 있어도 짝이 맞게 [시작, 끝) 위치를 구한다
    spans = []
    stack = []

    for match in re.finditer(r"<table|</table>", page):
        if match.group(0) == "<table":
            stack.append(match.start())
        elif stack:
            spans.append((stack.pop(), match.end()))

    spans.sort()

    return spans


def find_images(fragment):
    # 지연 로딩 사진(아이콘, 로고 svg, 너무 작은 사진 제외)
    images = []

    for match in re.finditer(r"<img[^>]*data-src='([^']+)'[^>]*>", fragment):
        source = match.group(1)

        if source.endswith(".svg"):
            continue

        side = placeholder_side(match.group(0))

        if side < MIN_IMAGE_SIDE:
            continue

        alt_match = re.search(r"alt='([^']*)'", match.group(0))
        alt = html.unescape(alt_match.group(1)) if alt_match else ""
        images.append({"source": "https:" + source if source.startswith("//") else source, "alt": alt, "side": side})

    return images


def to_text(fragment):
    return re.sub(r"\s+", " ", html.unescape(re.sub(r"<[^>]+>", " ", fragment))).strip()


def score_image(text, core_title, alt):
    # 소개 상자일수록 높은 점수: 제목이 앞에 나옴, 항목 이름(본명, 종족 등)이 많음, 사진 설명에 제목과 프로필이 있음
    score = 0

    if core_title in text[:TITLE_WINDOW]:
        score += 3

    score += min(len(set(INFOBOX_LABELS.findall(text))), 8)

    # 유튜브 프로필은 채널 아이콘이라 대표 사진으로 부적절하다
    if "유튜브" in alt:
        return score

    if core_title in alt:
        score += 3

    if "프로필" in alt:
        score += 2

    return score


def find_english_name(text, core_title):
    # 소개 상자에서 제목 바로 뒤에 나오는 영문 이름 (예: 아야츠노 유니 Ayatsuno Yuni)
    index = text.find(core_title)

    if index < 0:
        return None

    start = index + len(core_title)
    match = ENGLISH_NAME.search(text[start:start + ENGLISH_WINDOW])

    return match.group(0) if match else None


def find_candidates(page, title):
    core_title = re.sub(r"\(.*?\)", "", title).strip()
    candidates = {}
    table_texts = []

    for start, end in find_tables(page):
        table = page[start:end]
        images = find_images(table)

        if not 1 <= len(images) <= MAX_TABLE_IMAGES:
            continue

        text = to_text(table)
        score = score_image(text, core_title, images[0]["alt"])
        table_texts.append((score, text))

        # 같은 표의 둘째 사진부터는 한 점씩 낮춘다
        for index, image in enumerate(images):
            image_score = score_image(text, core_title, image["alt"]) - index

            if image_score <= 0:
                continue

            add_candidate(candidates, image, image_score, "소개 상자 표")

    # 표 밖(소개 상자가 표가 아닌 문서)에서 사진 설명에 제목과 프로필이 같이 있는 사진
    for image in find_images(page):
        alt = image["alt"]

        if core_title in alt and "프로필" in alt and "유튜브" not in alt:
            add_candidate(candidates, image, PROFILE_ALT_SCORE, "프로필 사진")

    og = find_og_image(page)

    if og:
        add_candidate(candidates, {"source": og, "alt": "문서 대표 이미지", "side": 0}, 1, "문서 대표")

    # 점수가 같으면 큰 사진이 먼저 온다
    ordered = sorted(candidates.values(), key=lambda candidate: (-candidate["score"], -candidate["side"]))[:MAX_CANDIDATES]
    table_texts.sort(key=lambda entry: -entry[0])
    english_name = None

    for score, text in table_texts:
        english_name = find_english_name(text, core_title)

        if english_name:
            break

    return ordered, english_name


def find_fallback_candidates(page):
    # 점수제로 후보를 하나도 못 찾았을 때만: 문서 앞쪽 사진 중 아이콘, 국기, 로고를 뺀 것 (확신 낮음, 크기 제한 없음, SVG 포함)
    candidates = {}

    for match in re.finditer(r"<img[^>]*data-src='([^']+)'[^>]*>", page):
        source = match.group(1)
        alt_match = re.search(r"alt='([^']*)'", match.group(0))
        alt = html.unescape(alt_match.group(1)) if alt_match else ""

        if FALLBACK_SKIP_ALT.search(alt):
            continue

        score = max(FALLBACK_SCORE - len(candidates), 1)
        add_candidate(candidates, {"source": "https:" + source if source.startswith("//") else source, "alt": alt,
                                   "side": placeholder_side(match.group(0))}, score, "문서 앞쪽 사진")

        if len(candidates) >= MAX_CANDIDATES:
            break

    return sorted(candidates.values(), key=lambda candidate: -candidate["score"])


def add_candidate(candidates, image, score, origin):
    current = candidates.get(image["source"])

    if current and current["score"] >= score:
        return

    candidates[image["source"]] = {"source": image["source"], "alt": image["alt"], "side": image["side"], "score": score, "origin": origin}


def find_og_image(page):
    match = re.search(r'og:image" content="([^"]+)"', page)

    if not match:
        return None

    source = match.group(1)

    if source.endswith(".svg"):
        return None

    return "https:" + source if source.startswith("//") else source


def build_item(item_id, entry):
    # entry: templates/장르_캐릭터/*.json의 캐릭터 한 명 (template, genre, name, url)
    url = entry["url"]
    item = {"id": item_id, "url": url, "title": "", "name": entry["name"], "template": entry["template"],
            "genre": entry["genre"], "file": "", "status": "new", "candidates": [], "confidence": "none", "error": None}

    try:
        page = fetch(url).decode("utf-8", "ignore")
        title = find_title(page)

        if not title:
            raise RuntimeError("문서 제목을 찾지 못했습니다")

        item["title"] = title
        candidates, english_name = find_candidates(page, title)

        # 점수제로 못 찾으면 문서 앞쪽 사진이라도 후보로 올린다(확신 낮음). 사진이 하나도 없을 때만 후보 없음
        if not candidates:
            candidates = find_fallback_candidates(page)

        item["candidates"] = candidates
        item["file"] = to_slug(english_name) if english_name else "item-{:03d}".format(item_id + 1)

        if candidates:
            item["confidence"] = "high" if candidates[0]["score"] >= HIGH_SCORE else "low"
    except Exception as error:
        item["error"] = str(error)

    return item


def sips_size(path):
    result = subprocess.run(["sips", "-g", "pixelWidth", "-g", "pixelHeight", str(path)],
                            capture_output=True, text=True, check=True)
    width = int(re.search(r"pixelWidth: (\d+)", result.stdout).group(1))
    height = int(re.search(r"pixelHeight: (\d+)", result.stdout).group(1))

    return width, height


def make_contain_png(source_path, target_path, work_dir):
    # 크롬으로 투명 정사각형(MAX_SIDE) 가운데에 비율을 유지해 그린다. sips가 못 여는 SVG도 되고 잘리지 않는다
    page_path = work_dir / (source_path.name + ".html")
    page_path.write_text(
        "<!doctype html><html><body style='margin:0;background:transparent'>"
        "<div style='width:" + str(MAX_SIDE) + "px;height:" + str(MAX_SIDE) + "px;display:flex;align-items:center;justify-content:center'>"
        "<img src='" + source_path.name + "' style='width:" + str(CONTAIN_FILL_PERCENT) + "%;height:" + str(CONTAIN_FILL_PERCENT) + "%;object-fit:contain'>"
        "</div></body></html>", encoding="utf-8")
    target_path.unlink(missing_ok=True)
    subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--default-background-color=00000000",
                    "--user-data-dir=" + str(work_dir / "chrome-profile"),
                    "--window-size=" + str(MAX_SIDE) + "," + str(MAX_SIDE), "--screenshot=" + str(target_path),
                    page_path.as_uri()], capture_output=True, timeout=60)

    if not target_path.exists():
        raise RuntimeError("크롬으로 PNG를 그리지 못했습니다")

    return MAX_SIDE


def make_top_square_png(source_path, target_path, work_dir, side):
    # 크롬으로 정사각형(side)을 꽉 채우되 위쪽(얼굴)을 기준으로 그린다. sips -c는 --cropOffset을 무시하고 가운데를 자른다
    page_path = work_dir / (source_path.name + ".top.html")
    page_path.write_text(
        "<!doctype html><html><body style='margin:0;background:transparent'>"
        "<img src='" + source_path.name + "' style='display:block;width:" + str(side) + "px;height:" + str(side) + "px;"
        "object-fit:cover;object-position:center top'>"
        "</body></html>", encoding="utf-8")
    target_path.unlink(missing_ok=True)
    subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--default-background-color=00000000",
                    "--user-data-dir=" + str(work_dir / "chrome-profile"),
                    "--window-size=" + str(side) + "," + str(side), "--screenshot=" + str(target_path),
                    page_path.as_uri()], capture_output=True, timeout=60)

    if not target_path.exists():
        raise RuntimeError("크롬으로 PNG를 그리지 못했습니다")


def make_square_png(source_path, target_path, work_dir):
    subprocess.run(["sips", "-s", "format", "png", str(source_path), "--out", str(target_path)],
                   capture_output=True, check=True)
    width, height = sips_size(target_path)
    side = min(width, height)

    # 세로가 길면 위쪽(얼굴) 기준, 가로가 길면 가운데 기준으로 자른다
    if height > width:
        converted_path = work_dir / (source_path.stem + "-converted.png")
        shutil.move(str(target_path), str(converted_path))
        make_top_square_png(converted_path, target_path, work_dir, min(side, MAX_SIDE))
        return side

    if width > height:
        subprocess.run(["sips", "-c", str(height), str(height), str(target_path)], capture_output=True, check=True)

    if side > MAX_SIDE:
        subprocess.run(["sips", "-Z", str(MAX_SIDE), str(target_path)], capture_output=True, check=True)

    return side


def make_png(source_path, target_path, work_dir, crop):
    # 검토 화면의 자르기 버튼: 켜면 정사각형으로 자르고(make_square_png), 끄면(기본) 자르지 않고 투명 정사각형 가운데에 통째로 그린다. SVG는 sips가 못 열어서 항상 자르지 않는다
    if crop and source_path.suffix != ".svg":
        return make_square_png(source_path, target_path, work_dir)

    return make_contain_png(source_path, target_path, work_dir)


def unique_upload_name(sub_dir, name, taken, own=None):
    # 업로드 폴더에 같은 파일명이 있으면(다른 대상의 파일) -2, -3을 붙인다. taken은 이번 저장에서 이미 쓴 이름, own은 이 캐릭터의 지금 파일명(덮어써도 됨)
    folder = UPLOAD_DIR / sub_dir
    candidate = name
    number = 2

    while ((folder / (candidate + ".png")).exists() and candidate + ".png" != own) or candidate in taken:
        candidate = name + "-" + str(number)
        number += 1

    return candidate


def normalize(text):
    # 앞뒤 공백을 지우고 연속 공백은 한 칸으로 (DB는 앞 공백, 가운데 공백 차이를 다른 이름으로 본다)
    return " ".join(str(text).split())


def name_key(text):
    # DB 비교 규칙(대소문자 무시, 뒤 공백 무시)에 맞춘 비교용 값
    return normalize(text).casefold()


def sql_text(text):
    return "'" + text.replace("\\", "\\\\").replace("'", "''") + "'"


def run_mysql(sql):
    result = subprocess.run(MYSQL + ["-N", "-B", "-e", sql], capture_output=True, text=True)

    if result.returncode != 0:
        raise RuntimeError(result.stderr.strip())

    return [line.split("\t") for line in result.stdout.splitlines() if line]


def default_child_name(group_name):
    # 상위마다 있는 기본 하위(is_default = 1)의 이름. 상위 '기타' 아래만 '기타'이고 그 밖은 '{상위명} 기타'
    return group_name + " " + DEFAULT_NAME


def read_input(json_path):
    # {"template": 이름, "genre": 장르, "characters": [{"name": 이름, "url": 나무위키 주소}]}
    try:
        data = json.loads(json_path.read_text(encoding="utf-8"))
    except Exception as error:
        raise RuntimeError(json_path.name + ": JSON을 읽을 수 없습니다 (" + str(error) + ")")

    if not isinstance(data, dict):
        raise RuntimeError(json_path.name + ": 템플릿 하나({ ... })여야 합니다")

    template = normalize(data.get("template", ""))
    genre = normalize(data.get("genre", ""))
    characters = data.get("characters") or []
    entries = []
    problems = []
    seen = set()

    if not template or not genre:
        problems.append("template, genre가 비어 있습니다")

    if not characters:
        problems.append("characters가 비어 있습니다")

    for character in characters:
        name = normalize(character.get("name", ""))
        url = urllib.parse.unquote(normalize(character.get("url", "")))

        if not name or name == DEFAULT_NAME or name == default_child_name(genre):
            problems.append("이름이 비어 있거나 '" + DEFAULT_NAME + "', '" + default_child_name(genre) + "'인 캐릭터가 있습니다")
            continue

        if not url.startswith(URL_PREFIX):
            problems.append(name + ": 나무위키 주소(" + URL_PREFIX + "...)가 아닙니다")
            continue

        if name_key(name) in seen:
            problems.append(name + ": 두 번 있습니다")
            continue

        seen.add(name_key(name))
        entries.append({"template": template, "genre": genre, "name": name, "url": url})

    if problems:
        raise RuntimeError(json_path.name + "\n  " + "\n  ".join(problems))

    return {"template": template, "genre": genre}, entries


def load_db_state():
    # 로컬 DB에 이미 있는 장르/캐릭터 템플릿과 캐릭터(공식 이미지 유무)
    templates = set(name_key(row[0]) for row in run_mysql(
        "SELECT name FROM template WHERE template_type = 'CHARACTER'"))
    characters = {}

    # 캐릭터 값: 지금 공식 이미지의 file_path (없으면 None)
    for genre, name, file_path in run_mysql(
            "SELECT g.name, c.name, (SELECT t.file_path FROM thumbnail_image t WHERE t.user_id IS NULL"
            " AND t.target_type = 'CHARACTER' AND t.target_id = c.character_id LIMIT 1)"
            " FROM category_character c JOIN category_character_group g ON g.character_group_id = c.character_group_id"):
        characters[(name_key(genre), name_key(name))] = None if file_path == "NULL" else file_path

    return templates, characters


def template_info(block, count, db_templates):
    # 검토 화면 머리줄에 쓰는 값
    return {"template": block["template"], "genre": block["genre"], "count": count,
            "status": "exists" if name_key(block["template"]) in db_templates else "new"}


def describe_file(json_path, db_templates):
    # 시작 화면 목록 한 줄
    try:
        block, entries = read_input(json_path)
    except Exception as error:
        return None, "오류: " + str(error).splitlines()[0] + " (선택하면 자세히 보여 줍니다)"

    info = template_info(block, len(entries), db_templates)
    state = "새 템플릿" if info["status"] == "new" else "기존 템플릿에 추가"

    return block, block["template"] + " · 캐릭터 " + str(len(entries)) + "명 · " + state


def pick_file(files, lines):
    # 방향키로 JSON 하나를 고른다. 고르지 않고 끝내면 None
    def run(screen):
        curses.curs_set(0)
        current = 0

        while True:
            screen.erase()
            screen.addstr(0, 0, "템플릿을 고르세요 (↑↓ 이동, Enter 선택, q 종료)")

            for index, path in enumerate(files):
                marker = "> " if index == current else "  "
                text = marker + path.name.ljust(24) + lines[index]
                attribute = curses.A_REVERSE if index == current else curses.A_NORMAL
                screen.addnstr(index + 2, 0, text, max(screen.getmaxyx()[1] - 1, 1), attribute)

            screen.refresh()
            key = screen.getch()

            # 터미널에 따라 화살표가 ESC [ A 또는 ESC O A 그대로 들어온다
            if key == 27 and screen.getch() in (ord("["), ord("O")):
                key = {ord("A"): curses.KEY_UP, ord("B"): curses.KEY_DOWN}.get(screen.getch(), -1)

            if key in (curses.KEY_UP, ord("k")):
                current = (current - 1) % len(files)
            elif key in (curses.KEY_DOWN, ord("j")):
                current = (current + 1) % len(files)
            elif key in (curses.KEY_ENTER, 10, 13):
                return current
            elif key == ord("q"):
                return None

    locale.setlocale(locale.LC_ALL, "")

    return curses.wrapper(run)


def write_sql(template, genre, names, images, saved_at):
    # images: [(이름, 파일명, 바이트 수)]
    lines = [
        "-- 장르/캐릭터 템플릿 데이터 (tools/namu-wiki-thumb-downloader/장르_캐릭터.py가 " + saved_at.strftime("%Y-%m-%d %H:%M:%S") + "에 생성)",
        "-- 적용: mysql -uroot --default-character-set=utf8mb4 miku_miku_reservation < 이 파일",
        "-- 여러 번 실행해도 결과가 같다(이미 있는 템플릿, 장르, 캐릭터, 연결은 건너뛰고 캐릭터 이미지는 교체). 설명은 넣지 않는다(NULL).",
        "-- 이미지 파일: {업로드 폴더}/" + IMAGE_SUB_DIR + "/ 아래 " + str(len(images)) + "개 (로컬 " + str(UPLOAD_DIR) + ")",
        "",
        "SET NAMES utf8mb4;",
        "",
        "-- ---------------------------------------------------------------- 템플릿 " + template + " / 장르 " + genre,
        "INSERT IGNORE INTO template (template_type, name) VALUES ('CHARACTER', " + sql_text(template) + ");",
        "SET @template_id = (SELECT template_id FROM template WHERE template_type = 'CHARACTER' AND name = " + sql_text(template) + ");",
        "INSERT IGNORE INTO category_character_group (name) VALUES (" + sql_text(genre) + ");",
        "SET @group_id = (SELECT character_group_id FROM category_character_group WHERE name = " + sql_text(genre) + ");",
        "INSERT IGNORE INTO category_character (character_group_id, name, is_default) VALUES (@group_id, " + sql_text(default_child_name(genre)) + ", 1);",
    ]

    if names:
        lines += [
            "",
            "-- 캐릭터와 템플릿 연결",
            "INSERT IGNORE INTO category_character (character_group_id, name) VALUES",
            ",\n".join("  (@group_id, " + sql_text(name) + ")" for name in names) + ";",
            "INSERT IGNORE INTO template_character_map (template_id, character_id)",
            "SELECT @template_id, character_id",
            "FROM category_character",
            "WHERE character_group_id = @group_id AND name IN (" + ", ".join(sql_text(name) for name in names) + ");",
        ]

    # 캐릭터 공식 이미지는 지우고 다시 넣는다(사진 교체). 여러 번 실행해도 결과가 같다
    for name, file_name, size in images:
        path = IMAGE_SUB_DIR + "/" + file_name
        lines += [
            "",
            "DELETE t FROM thumbnail_image t JOIN category_character c ON c.character_id = t.target_id",
            "WHERE t.user_id IS NULL AND t.target_type = 'CHARACTER' AND c.character_group_id = @group_id AND c.name = " + sql_text(name) + ";",
            "INSERT INTO thumbnail_image (user_id, target_type, target_id, file_path, original_name, file_size)",
            "SELECT NULL, 'CHARACTER', c.character_id, " + sql_text(path) + ", " + sql_text(file_name) + ", " + str(size),
            "FROM category_character c",
            "WHERE c.character_group_id = @group_id AND c.name = " + sql_text(name) + ";",
        ]

    SQL_DIR.mkdir(parents=True, exist_ok=True)
    sql_path = SQL_DIR / ("seed-template-" + saved_at.strftime("%Y%m%d-%H%M%S") + ".sql")
    sql_path.write_text("\n".join(lines) + "\n", encoding="utf-8")

    return sql_path


class ReviewSession:
    """검토 화면이 쓰는 상태: 템플릿, 문서별 후보, 받아 둔 사진, 저장 결과"""

    def __init__(self, block, info, items, work_dir):
        self.block = block
        self.info = info
        self.items = items
        self.work_dir = work_dir
        self.image_cache = {}
        self.cache_lock = threading.Lock()
        self.download_slots = threading.Semaphore(IMAGE_DOWNLOAD_PARALLEL)
        self.saved = False
        self.save_lock = threading.Lock()
        self.report = None
        self.old_files = []

    def candidate_image(self, item_id, candidate_index):
        item = self.items[item_id]
        source = item["candidates"][candidate_index]["source"]

        with self.cache_lock:
            if source in self.image_cache:
                return source, self.image_cache[source]

        with self.download_slots:
            data = fetch(source, referer="https://namu.wiki/")

        with self.cache_lock:
            self.image_cache[source] = data

        return source, data

    def save(self, choices):
        # choices: [{"id": 문서 번호, "candidate": 후보 번호, "file": 파일명}] 제외한 문서는 보내지 않는다
        results = []
        images = []
        names = []
        taken = set()
        folder = UPLOAD_DIR / IMAGE_SUB_DIR
        OUTPUT_DIR.mkdir(parents=True, exist_ok=True)
        folder.mkdir(parents=True, exist_ok=True)
        report = {"results": results, "copied": 0, "skipped": 0, "sqlFile": None, "dbOk": False, "dbError": None}

        for choice in choices:
            item = self.items[choice["id"]]
            result = {"name": item["name"], "file": None, "side": 0, "skipped": False, "error": None}

            # 사진을 받지 못한 캐릭터 중 이미지가 이미 있는 캐릭터는 지금 사진을 두고 템플릿 연결만 한다
            if item["status"] == "exists-image" and not item["candidates"]:
                result["skipped"] = True
                names.append(item["name"])
                results.append(result)
                continue

            try:
                source, data = self.candidate_image(choice["id"], choice["candidate"])
                source_path = self.work_dir / ("source-" + str(choice["id"]) + "." + source.rsplit(".", 1)[-1].lower())
                source_path.write_bytes(data)
                old = item.get("oldFile")
                own = old.rsplit("/", 1)[-1] if old else None
                name = unique_upload_name(IMAGE_SUB_DIR, to_slug(choice.get("file", "")) or "item-{:03d}".format(choice["id"] + 1), taken, own)
                output_path = OUTPUT_DIR / (name + ".png")
                side = make_png(source_path, output_path, self.work_dir, choice.get("crop"))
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

        sql_path = write_sql(self.block["template"], self.block["genre"], names, images, datetime.datetime.now())
        report["sqlFile"] = str(sql_path.relative_to(TOOLS_DIR.parents[1]))

        with sql_path.open("rb") as sql_file:
            executed = subprocess.run(MYSQL, stdin=sql_file, capture_output=True)

        report["dbOk"] = executed.returncode == 0
        report["dbError"] = executed.stderr.decode("utf-8", "ignore").strip() or None

        if report["dbOk"]:
            for old in self.old_files:
                (UPLOAD_DIR / old).unlink(missing_ok=True)

        return report


def make_handler(session, server_holder):
    class Handler(BaseHTTPRequestHandler):

        def log_message(self, format, *args):
            pass

        def send_bytes(self, status, content_type, body):
            self.send_response(status)
            self.send_header("Content-Type", content_type)
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)

        def send_json(self, status, value):
            self.send_bytes(status, "application/json; charset=utf-8", json.dumps(value, ensure_ascii=False).encode("utf-8"))

        def do_GET(self):
            path = urllib.parse.urlparse(self.path).path

            if path == "/":
                self.send_bytes(200, "text/html; charset=utf-8", REVIEW_PAGE.read_bytes())
            elif path == "/api/items":
                self.send_json(200, {"template": session.info, "items": session.items})
            elif path.startswith("/img/"):
                self.send_image(path)
            else:
                self.send_bytes(404, "text/plain; charset=utf-8", b"not found")

        def send_image(self, path):
            try:
                _, _, item_id, candidate_index = path.split("/")
                source, data = session.candidate_image(int(item_id), int(candidate_index))
                extension = source.rsplit(".", 1)[-1].lower()
                self.send_bytes(200, CONTENT_TYPES.get(extension, "application/octet-stream"), data)
            except Exception:
                self.send_bytes(502, "text/plain; charset=utf-8", b"image fetch failed")

        def do_POST(self):
            if urllib.parse.urlparse(self.path).path != "/api/save":
                self.send_bytes(404, "text/plain; charset=utf-8", b"not found")
                return

            with session.save_lock:
                if session.saved:
                    self.send_json(409, {"error": "이미 저장했습니다"})
                    return

                length = int(self.headers.get("Content-Length", "0"))
                choices = json.loads(self.rfile.read(length).decode("utf-8"))
                session.report = session.save(choices)
                session.saved = True

            self.send_json(200, session.report)
            threading.Thread(target=server_holder["server"].shutdown).start()

    return Handler


def start_server(session):
    server_holder = {}
    handler = make_handler(session, server_holder)

    for port in range(PORT_START, PORT_START + PORT_TRIES):
        try:
            server = ThreadingHTTPServer(("127.0.0.1", port), handler)
        except OSError:
            continue

        server_holder["server"] = server

        return server, port

    raise RuntimeError("열 수 있는 포트가 없습니다 (" + str(PORT_START) + "~" + str(PORT_START + PORT_TRIES - 1) + ")")


def open_browser(url):
    result = subprocess.run(["open", "-a", "Google Chrome", url], capture_output=True)

    if result.returncode != 0:
        webbrowser.open(url)


def choose_file(db_templates):
    files = sorted(TEMPLATES_DIR.glob("*.json"))

    if not files:
        raise RuntimeError(str(TEMPLATES_DIR) + " 에 JSON 파일이 없습니다")

    lines = [describe_file(path, db_templates)[1] for path in files]

    return pick_file(files, lines)


def run(json_path, db_templates, db_characters):
    block, entries = read_input(json_path)
    info = template_info(block, len(entries), db_templates)
    state = "새 템플릿" if info["status"] == "new" else "기존 템플릿에 추가"
    print("템플릿 " + block["template"] + " / 장르 " + block["genre"] + " : 캐릭터 " + str(len(entries)) + "명, " + state)
    items = []

    for index, entry in enumerate(entries):
        item = build_item(index, entry)
        key = (name_key(entry["genre"]), name_key(entry["name"]))

        if key in db_characters:
            item["oldFile"] = db_characters[key]
            item["status"] = "exists-image" if db_characters[key] else "exists"

        items.append(item)
        state = item["error"] if item["error"] else item["confidence"]
        print("[" + str(index + 1) + "/" + str(len(entries)) + "] " + entry["name"] + " : " + state)
        time.sleep(REQUEST_INTERVAL_SECONDS)

    work_dir = Path(tempfile.mkdtemp())

    try:
        session = ReviewSession(block, info, items, work_dir)
        server, port = start_server(session)
        address = "http://127.0.0.1:" + str(port) + "/"
        print("\n검토 화면: " + address + " (저장하면 자동으로 종료됩니다)")
        open_browser(address)
        server.serve_forever()
        server.server_close()
    finally:
        shutil.rmtree(work_dir, ignore_errors=True)

    report = session.report

    if not report:
        print("저장하지 않고 종료했습니다")
        return

    failed = [r for r in report["results"] if r["error"]]
    print("저장했습니다 -> " + str(OUTPUT_DIR))

    print("업로드 폴더에 복사: " + str(report["copied"]) + "개 (사진을 받지 못해 지금 사진 유지 " + str(report["skipped"]) + "개, 실패 " + str(len(failed)) + "개)")

    for result in failed:
        print("  실패 " + result["name"] + " : " + result["error"])

    if report["sqlFile"]:
        print("SQL 파일: " + report["sqlFile"])
        print("로컬 DB 실행: " + ("성공" if report["dbOk"] else "실패\n" + str(report["dbError"])))


def main():
    try:
        db_templates, db_characters = load_db_state()
        index = choose_file(db_templates)
    except Exception as error:
        print("시작할 수 없습니다\n" + str(error))
        return 1

    if index is None:
        print("고르지 않고 종료했습니다")
        return 0

    json_path = sorted(TEMPLATES_DIR.glob("*.json"))[index]

    try:
        run(json_path, db_templates, db_characters)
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
