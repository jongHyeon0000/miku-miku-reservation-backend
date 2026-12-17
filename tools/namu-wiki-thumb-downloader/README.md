# 템플릿 이미지 도구 (장르/캐릭터, 제조사, 판매처, 시리즈, 템플릿 사진)

JSON 하나를 골라, 항목마다 나무위키 문서에서 대표 사진을 고르고, 저장을 누르면 로컬에 바로 넣는다.
규칙과 배경은 `doc/document/guide/template-data-guide.md`를 본다.

| 도구 | JSON 폴더 | 넣는 곳 |
|---|---|---|
| `장르_캐릭터.py` | `templates/장르_캐릭터/` | 장르(= 템플릿), 캐릭터, 캐릭터 사진 |
| `제조사.py` | `templates/제조사/` | 제조사 상위(= 템플릿), 제조사, 제조사 로고 |
| `판매처.py` | `templates/판매처/` | 판매처 상위(= 템플릿), 판매처(사이트 주소 포함), 판매처 로고 |
| `템플릿.py` | `templates/템플릿/` | 이미 있는 템플릿(= 상위)의 사진(로고)만 |
| `시리즈.py` | `templates/시리즈/` (맨 위에 `series`가 있는 JSON만) | 시리즈 상위(= 템플릿), 하위, 사진 |

다섯 도구의 흐름(JSON 고르기 → 스캔 → 검토 화면 → 저장)은 같다. 아래는 장르_캐릭터 기준이고, 제조사, 판매처, 템플릿 사진, 시리즈의 다른 점은 맨 아래에 있다. 종류 데이터는 도구 없이 JSON(기록용)과 SQL로 넣었다.

## 사용법

### 1. `templates/장르_캐릭터/`에 JSON을 둔다

템플릿 하나 = JSON 파일 하나 (예: `templates/장르_캐릭터/stellive.json`, `templates/장르_캐릭터/touhou.json`).

```json
{
  "template": "스텔라이브",
  "genre": "스텔라이브",
  "characters": [
    { "name": "아야츠노 유니", "url": "https://namu.wiki/w/아야츠노 유니" },
    { "name": "하나요 히요리", "url": "https://namu.wiki/w/하나요 히요리" }
  ]
}
```

| 키 | 뜻 |
|---|---|
| `template` | 템플릿 이름. 템플릿이 곧 장르라 `genre`와 같아야 한다(다르면 시작하지 않는다). 로컬 DB에 같은 장르가 있으면 그 템플릿에 추가, 없으면 새로 만든다 |
| `genre` | 장르(상위) 이름. 없으면 새로 만들고 그 장르의 기본 하위 `{장르} 기타`(is_default = 1)도 만든다 |
| `name` | DB에 들어갈 캐릭터 이름. 나무위키 문서 제목이 아니라 이 값이 들어간다 |
| `url` | 나무위키 문서 주소 (`https://namu.wiki/w/...`, 한글 그대로 써도 된다) |

이름의 앞뒤 공백, 연속 공백은 도구가 정리한다. 이름이 비었거나 `기타`, `{상위} 기타`이거나, 주소가 나무위키가 아니거나, 같은 이름이 두 번 있으면 그 파일은 시작하지 않고 이유를 보여 준다.

### 2. 실행하고 JSON을 고른다 (맥 터미널, 저장소 폴더에서)

```bash
python3 tools/namu-wiki-thumb-downloader/장르_캐릭터.py
```

로컬 MariaDB가 켜져 있어야 한다. 처음에 목록이 뜬다. `↑` `↓`로 옮기고 `Enter`로 고른다(`q`는 종료).

```
템플릿을 고르세요 (↑↓ 이동, Enter 선택, q 종료)

> stellive.json           스텔라이브 · 캐릭터 14명 · 새 템플릿
  touhou.json             동방 프로젝트 · 캐릭터 120명 · 기존 템플릿에 추가
```

고르면 진행 상황이 찍힌다(문서 사이 1.5초 간격, 100명이면 약 3분).

```
템플릿 스텔라이브 / 장르 스텔라이브 : 캐릭터 14명, 새 템플릿
[1/14] 아야츠노 유니 : high
...
검토 화면: http://127.0.0.1:8765/ (저장하면 자동으로 종료됩니다)
```

### 3. 크롬 검토 화면에서 고르고 저장한다

스캔이 끝나면 크롬이 저절로 열린다.

- 맨 위 줄에 템플릿 이름, 장르, 캐릭터 수, `새 템플릿` / `기존 템플릿에 추가`가 나온다.
- **확인 필요** 칸부터 본다. 빨간 테두리 카드는 확신 낮음, 사진 없음, 받기 실패, 또는 `문서 제목이 다릅니다`(주소가 다른 문서로 넘어감)이다.
- 사진이 틀리면 **다른 후보**를 눌러 아래 작은 사진 중 하나를 클릭한다. 캐릭터째 빼려면 **제외**를 체크한다.
- 파일명 칸(영문)은 소개 상자에서 자동으로 채워진다. 이상하면 고친다.
- 카드의 상태: `새 캐릭터` / `이미 있는 캐릭터` / `이미 있는 캐릭터 · 사진 있음`. 사진이 이미 있는 캐릭터는 처음부터 **제외**에 체크되어 있다. 사진을 바꾸려면 제외를 풀고 사진을 고른다
- 다 봤으면 오른쪽 위 **저장**을 누른다.

### 4. 결과 창을 확인한다

저장을 누르면 도구가 순서대로 한다.

1. 캐릭터 사진을 `output/`에 1:1 PNG로 저장 (한 변 최대 1024px). 기본은 자르지 않고 투명 정사각형 가운데에 통째로 넣고, 카드의 `잘라서 넣기` 버튼을 켜면 정사각형으로 자른다(세로가 길면 위쪽, 가로가 길면 가운데). 다섯 도구 모두 같다
2. 로컬 업로드 폴더 `~/dev-tools/dev-resource/miku-miku-reservation/uploads/template/thumbnail-image/template-character/`에 복사 (같은 파일명이 있으면 `-2`)
3. `doc/database/dml/seed-template-{날짜-시각}.sql` 작성 (설명 없음, `file_size`는 실제 바이트)
4. 로컬 DB에 그 SQL 실행

결과 창과 터미널에 `업로드 폴더에 복사 N개`, `SQL 파일`, `로컬 DB 실행: 성공`이 나오면 끝이다. 실패하면 MariaDB 에러가 그대로 나온다. SQL은 여러 번 실행해도 결과가 같으니, 고친 뒤 그 파일만 다시 실행하면 된다.

### 5. 앱에서 확인한다

템플릿 가져오기 화면(`GET /api/template`, `GET /api/template/import-preview`)에 캐릭터와 사진이 나온다.

## 알아 둘 것

- 제외하지 않은 캐릭터는 저장할 때 **고른 사진으로 완전히 바뀐다**(새 파일, DB 행 교체, 파일명이 달라지면 옛 파일 삭제). 잘못 골랐으면 다시 실행해서 그 캐릭터만 제외를 풀고 저장한다.
- 제외한 캐릭터는 건드리지 않는다. 사진을 못 받은 새 캐릭터는 넣지 않는다.
- 점수제로 후보를 못 찾으면 문서 앞쪽 사진(아이콘, 국기, 로고 제외)을 **확신 낮음** 후보로 올린다. 문서에 사진이 하나도 없을 때만 `후보 없음`이 뜬다. SVG 사진은 sips가 못 열어서 자르기 버튼과 상관없이 자르지 않는다.
- 템플릿(장르) 사진은 `템플릿.py`가 넣는다(맨 아래).
- 시리즈, 종류, 판매처 템플릿은 이 도구가 다루지 않는다.
- 운영 반영은 로컬에서 다 만든 뒤 덤프 이관으로 한다.

## 제조사 (`제조사.py`)

```bash
python3 tools/namu-wiki-thumb-downloader/제조사.py
```

JSON은 `templates/제조사/`에 둔다.

```json
{
  "template": "전체 제조사",
  "makers": [
    { "name": "세가(SEGA)", "url": "https://namu.wiki/w/세가" },
    { "name": "마기아츠(MAGI ARTS)", "url": "" }
  ],
  "groups": [
    { "template": "경품(プライズ)", "makers": ["세가(SEGA)"] },
    { "template": "피규어", "makers": ["마기아츠(MAGI ARTS)"] }
  ]
}
```

장르_캐릭터와 다른 점만 적는다.

- 최상위 `template`은 검토 화면의 제목일 뿐이고 DB에 템플릿을 만들지 않는다("전체"는 서버가 모든 템플릿의 합으로 계산한다).
- `genre`가 없고 `groups`가 상위다. 묶음 하나가 제조사 상위(`template_maker_group`) 하나이고, 그 상위가 곧 템플릿이다. 상위마다 기본 하위 `{상위} 기타`(is_default = 1)를 만든다(JSON에 적지 않는다).
- `makers`의 제조사는 **모두 묶음 하나에만** 들어가야 한다(빠지거나 두 묶음에 있으면 시작하지 않는다). 여러 분야를 하는 회사는 대표 묶음 하나에 둔다.
- `url`을 비우면 문서를 받지 않고 **이름만** 넣는다(카드에 `문서 없음`). 로고는 나중에 직접 넣는다.
- 후보는 사진 설명에 `로고`가 있는 사진이다. 설명에 문서 제목까지 있으면 확신 높음. 없으면(외부 이미지 로고 등) 문서 앞쪽 사진을 확신 낮음으로 올린다.
- 로고도 기본은 자르지 않는다(투명 1024×1024 정사각형 가운데에 비율 유지, SVG 로고도 된다). 자르기 버튼은 캐릭터와 같다.
- 파일명은 이름의 괄호 안 영문에서 만든다(`세가(SEGA)` → `sega.png`). 업로드 폴더는 `template/thumbnail-image/template-maker/`.
- SQL 파일은 `doc/database/dml/seed-template-maker-{날짜-시각}.sql`.

## 판매처 (`판매처.py`)

```bash
python3 tools/namu-wiki-thumb-downloader/판매처.py
```

JSON은 `templates/판매처/`에 둔다.

```json
{
  "template": "전체 판매처",
  "shops": [
    { "name": "피규어프레소", "url": "https://namu.wiki/w/피규어프레소", "site": "https://www.figurepresso.com/", "file": "figurepresso" },
    { "name": "굿스마일컴퍼니 by PW", "url": "https://namu.wiki/w/굿스마일 컴퍼니", "site": "https://smartstore.naver.com/gsc_korea_dt_pw", "file": "goodsmile-pw" },
    { "name": "코믹스아트", "url": "", "site": "https://www.comics-art.co.kr/", "file": "comics-art" },
    { "name": "팝업스토어", "url": "", "site": "", "file": "" }
  ],
  "groups": [
    { "template": "국내 피규어샵", "shops": ["피규어프레소", "코믹스아트"] }
  ]
}
```

제조사와 다른 점만 적는다.

- `url`은 로고를 가져올 나무위키 문서다. 판매처 문서가 없으면 회사 문서를 빌려도 된다(굿스마일 PW, BH, 코리아는 모두 `굿스마일 컴퍼니` 문서). 같은 로고를 여러 판매처가 써도 된다.
- `site`는 DB `template_shop.url`(판매처 바로가기)에 들어간다. 오프라인(행사, 매장)은 비운다.
- 사진 찾는 순서: 나무위키 로고 → 없으면 `site`의 대표 이미지(og:image, 확신 낮음) → 둘 다 없으면 **이름만** 넣는다(터미널에 이유가 나온다). 사이트가 자동 접속을 막으면(403) 이름만 들어가니 로고는 직접 넣는다.
- 파일명은 `file`이다(`url`이나 `site`가 있으면 필수). 업로드 폴더는 `template/thumbnail-image/template-shop/`.
- 판매처는 묶음(상위 `template_shop_group` = 템플릿) 하나에만 들어간다. 상위마다 기본 하위 `{상위} 기타`(is_default = 1)를 만들고, 기타는 템플릿 항목으로 세지 않는다.
- SQL 파일은 `doc/database/dml/seed-template-shop-{날짜-시각}.sql`.

## 템플릿 사진 (`템플릿.py`)

```bash
python3 tools/namu-wiki-thumb-downloader/템플릿.py
```

JSON은 `templates/템플릿/`에 종류마다 하나 둔다.

```json
{
  "templateType": "CHARACTER",
  "templates": [
    { "name": "홀로라이브(hololive)", "url": "https://namu.wiki/w/홀로라이브 프로덕션", "file": "hololive" }
  ]
}
```

제조사와 다른 점만 적는다.

- 상위, 하위는 만들지 않고 템플릿(= 상위, `template_xxx_group`) 사진만 넣는다(`target_type`은 `CHARACTER_GROUP` 등). `name`은 로컬 DB에 이미 있는 그 종류(`templateType`)의 템플릿 이름이어야 한다(없으면 시작하지 않는다).
- `url`은 로고를 가져올 나무위키 문서, `file`은 영문 파일명이다(모두 필수).
- 후보는 사진 설명에 `로고`가 있거나 설명이 이름 그대로인 사진이다. 설명이 `{이름} 로고`이거나 이름 그대로면 1순위다(이름은 문서 제목, 템플릿 이름의 괄호 밖과 안).
- 사진이 이미 있는 템플릿은 처음부터 제외에 체크되어 있다. 제외를 풀면 사진을 바꾼다.
- 업로드 폴더는 `template/thumbnail-image/template/`, SQL 파일은 `doc/database/dml/seed-template-image-{날짜-시각}.sql`.

## 시리즈 (`시리즈.py`)

```
python3 tools/namu-wiki-thumb-downloader/시리즈.py
```

```json
{
  "template": "하츠네 미쿠(初音ミク)",
  "series": [
    { "name": "유키미쿠(雪ミク)", "url": "https://namu.wiki/w/유키미쿠", "file": "snow-miku" },
    { "name": "사쿠라미쿠(桜ミク)", "url": "", "file": "sakura-miku" }
  ]
}
```

템플릿 사진과 다른 점만 적는다.

- `template`은 시리즈 상위(= 템플릿) 이름, `name`은 시리즈 하위 이름이다. 없는 상위, 하위는 만들고(상위를 만들면 기본 하위 `{상위명} 기타`도) 있는 것은 건너뛴다. `templates/시리즈/series.json`은 기록용이라 목록에 나오지 않는다.
- 후보 점수와 자르기 버튼은 캐릭터와 같다.
- `url`을 비우면 카드에 `문서 없음`으로 나오고 저장 때 이름만 넣는다. 사진은 직접 넣는다(사쿠라미쿠는 받은 webp를 직접 넣었다: `seed-template-series-image-sakura-miku.sql`).
- 업로드 폴더는 `template/thumbnail-image/template-series/`, SQL 파일은 `doc/database/dml/seed-template-series-{날짜-시각}.sql`.
