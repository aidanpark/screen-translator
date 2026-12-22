#!/usr/bin/env python3
"""Generates the product pages (docs/index.html, docs/<topic>/, docs/ko/...) and docs/sitemap.xml.
Run from the repo root:  python3 docs/_build/site.py
GitHub Pages (Jekyll) skips underscore folders, so _build is not served.
Every claim here must match the app. Check the code before changing a number.
"""
import json, os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SITE = "https://aidanpark.github.io"
PATH = "/screen-translator/"
BASE = SITE + PATH
STORE = "https://play.google.com/store/apps/details?id=com.galaxy.airviewdictionary"
GUIDE_LANGS = ["ko", "ja", "zh-CN", "zh-TW", "es", "pt-BR", "fr", "de", "ru", "id", "vi", "th", "tr", "ar", "hi"]

CSS = """
:root{color-scheme:light dark;--bg:light-dark(#fff,#121413);--ink:light-dark(#17201c,#edf2ef);--soft:light-dark(#56635d,#a5b2ab);
--field:light-dark(#ffb323,#ffb323);--panel:light-dark(#f3f5f4,#1d211f);--line:light-dark(#d9dfdc,#343b37);--act:light-dark(#00704e,#5fd3a8)}
*{box-sizing:border-box;margin:0;min-width:0}
body{background:var(--bg);color:var(--ink);font:17px/1.6 system-ui,-apple-system,"Segoe UI",Roboto,"Noto Sans KR",sans-serif;overflow-x:clip}
:lang(ko){word-break:keep-all;overflow-wrap:anywhere}
a{color:var(--act)}img,video{max-width:100%;height:auto;display:block}
nav,main>section,footer{padding-inline:max(5vw,18px)}
nav>div,main>section>div,footer>div{max-width:1080px;margin-inline:auto}
nav{background:#ffb323}nav>div{display:flex;flex-wrap:wrap;gap:4px 20px;align-items:center;padding-block:10px}
nav a{color:#231700;text-decoration:none;font-size:15px;padding:8px 0}nav a:hover{text-decoration:underline}
nav .brand{display:flex;gap:10px;align-items:center;font-weight:700;margin-inline-end:auto}nav img{width:32px;height:32px;border-radius:8px}
nav [aria-current]{font-weight:700;text-decoration:underline;text-underline-offset:4px}
.hero{background:#ffb323;color:#231700}.hero>div{display:grid;grid-template-columns:minmax(0,1fr) minmax(0,1fr);gap:28px 52px;align-items:center;padding-block:36px 56px}
h1{font-size:clamp(32px,4.6vw,50px);line-height:1.08;letter-spacing:-.02em;text-wrap:balance}
:lang(ko) h1{line-height:1.22}
.hero p{font-size:19px;margin-top:18px;max-width:34em}.hero .note{font-size:15px;margin-top:12px}
.btn{display:inline-block;background:#231700;color:#fff;text-decoration:none;font-weight:600;padding:13px 24px;border-radius:10px;margin-top:24px}
:focus-visible{outline:3px solid var(--act);outline-offset:3px}.hero :focus-visible,nav :focus-visible{outline-color:#231700}
.shot{border-radius:16px;box-shadow:0 14px 34px #6b430055;width:100%}
figcaption{font-size:14px;margin-top:10px}
main>section>div{padding-block:44px 0}main>section:last-child>div{padding-bottom:64px}
h2{font-size:28px;line-height:1.2;letter-spacing:-.01em;margin-bottom:16px;text-wrap:balance}h3{font-size:19px;margin-bottom:4px}
section p,section li,dd{max-width:68ch}p+p{margin-top:12px}ul,ol{padding-inline-start:1.3em}li+li{margin-top:8px}
.uses{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(260px,100%),1fr));gap:28px 40px}
.uses p{color:var(--soft)}
table{border-collapse:collapse;width:100%}th,td{text-align:start;vertical-align:top;padding:12px 16px 12px 0;border-top:1px solid var(--line)}
th{width:30%;font-weight:600}
dt{font-weight:650;font-size:18px}dd{margin:4px 0 22px}
footer{border-top:1px solid var(--line);font-size:14px;color:var(--soft)}footer>div{padding-block:22px 36px}footer a{color:inherit}footer p{max-width:none}
.mock{border-radius:16px;overflow:hidden;box-shadow:0 14px 34px #6b430055;color:#fff;font-size:16px;line-height:1.5}
.pop{background:#fff;color:#1c2320;border-radius:12px;padding:10px 14px;box-shadow:0 4px 16px #0004}.pop b{color:#2b5fc4;font-weight:600;display:block}
.game{background:linear-gradient(#273a6b,#8a5a86 60%,#2a2140);padding:26px 18px 18px;display:grid;gap:12px;align-content:end;min-height:310px}
.game .box{border:2px solid #cfd6ff;background:#0d1230e6;border-radius:8px;padding:12px 16px}.game small{color:#ffd77a;font-size:14px}
.manga{background:#fff;padding:20px;display:grid;grid-template-columns:1fr auto;gap:16px;align-items:center;min-height:310px;border:3px solid #222}
.manga .bub{writing-mode:vertical-rl;border:3px solid #222;border-radius:50%;padding:34px 26px;color:#111;font-size:22px;line-height:1.5;height:250px;display:grid;place-content:center}
.chat{background:#dfe8e4;padding:18px;display:grid;gap:12px;min-height:310px;align-content:center}
.chat>*{max-width:84%;justify-self:start;border-radius:14px;padding:10px 14px;color:#17201c}.chat .in{background:#fff}.chat .me{justify-self:end;background:#00704e;color:#fff}
@media(max-width:760px){.hero>div{grid-template-columns:minmax(0,1fr);padding-block:26px 40px}nav .brand{flex-basis:100%}th{width:36%}table{font-size:16px}}
"""

UI = {
 "en": dict(name="Screen Translate", nav=["Games","Manga","Chat","User guide"], other="한국어", get="Get it on Google Play",
   need="Free. One short ad, then no ads until you close the app. Android 8.0 or later.", steps="How to do it", limits="What it can’t do", faq="Questions", more="Other uses",
   demo="Illustration made for this page, not a screenshot of a real title or conversation.", privacy="Privacy policy", src="Source code", upd="Checked against version 2.8.16, December 2026."),
 "ko": dict(name="화면 번역", nav=["게임","만화","채팅","사용법"], other="English", get="Google Play에서 받기",
   need="무료입니다. 짧은 광고 1편을 보면 앱을 닫을 때까지 광고가 없습니다. Android 8.0 이상에서 동작합니다.", steps="사용 방법", limits="할 수 없는 일", faq="자주 묻는 질문", more="다른 용도",
   demo="이 페이지를 위해 만든 예시 화면이며, 실제 작품이나 대화의 화면이 아닙니다.", privacy="개인정보처리방침", src="소스 코드", upd="2026년 12월, 2.8.16 버전을 기준으로 확인했습니다."),
}

HOME = {
 "en": dict(
  title="Screen Translate: translate text in any Android app",
  meta="Screen Translate is a free Android app that translates text on your screen, on top of other apps. Point at a word, sentence or paragraph and the translation appears next to it. No copying.",
  h1="Point at text in any app and read it in your language",
  lead="Screen Translate is a free Android app that translates text on top of other apps. Drag the pointer onto a word, sentence or paragraph, hold it still, and the translation appears right there. There is nothing to copy and no app to switch to.",
  cap="Recorded in the app.",
  uses_h="What people use it for",
  uses=[("games","Games that were never translated","Point at a menu or a quest, or pin an area over the dialogue box so that each new line is translated."),
        ("manga","Raw manga, manhwa and webtoons","Reads vertical Japanese and speech bubbles, one bubble at a time."),
        ("chat","Chats in another language","Translate a message, type your answer in your own language, and paste the translated reply.")],
  facts_h="The facts",
  facts=[("Price","Free. One short video ad unlocks translation until you close the app. There is no subscription and no paid version."),
   ("Translate into","111 languages with the built-in Google engine."),
   ("Reads on screen","Latin-script languages, Chinese, Japanese, Korean, Hindi and other Devanagari languages, Arabic, Persian, Urdu, Russian, Ukrainian, Belarusian, Bulgarian and Thai. The source language can be detected automatically."),
   ("Needs your own Claude key","Greek, Hebrew, Tamil and other scripts that the app can’t read on the device. With a Claude API key, that part of the screen is sent to Claude as an image."),
   ("Translation engines","Google, with no setup. DeepL, OpenAI, Gemini and Claude work with your own API key, billed by that provider."),
   ("Modes","Word, sentence, paragraph, selected area, and a fixed area that is translated again whenever its text changes."),
   ("Platform","Android 8.0 or later. There is no iPhone or desktop version.")],
  limits=["It needs an internet connection to translate. Only reading the text happens on the phone.",
   "It can’t read apps that block screenshots, such as banking apps and protected video.",
   "It shows the translation in a small window. It does not replace the original text on the page.",
   "Decorative lettering, handwriting and very small text are often misread."],
  faq=[("Is there an app that translates my screen without copying text?","Yes, on Android. Screen Translate reads the text you point at, including text inside images and games that can’t be selected."),
   ("Does it send my screen anywhere?","Text is recognised on your phone, and the recognised text goes to the translation engine you chose. The exception is Claude with a language the app can’t read itself: then a cropped image of that part of the screen goes to Claude. We run no server that receives your text or your screen."),
   ("Is it really free?","Yes. You watch one short ad after opening the app, then translate without ads until you close it. If you connect DeepL or an AI engine, that provider may charge you for its use."),
   ("Is the source code available?","Yes, on GitHub, for personal and other noncommercial use.")]),
 "ko": dict(
  title="화면 번역: Android 앱 위에서 글자를 가리키면 번역됩니다",
  meta="화면 번역은 다른 앱 위에서 화면의 글자를 번역하는 무료 Android 앱입니다. 단어, 문장, 문단을 가리키면 그 옆에 번역이 표시됩니다. 복사할 필요가 없습니다.",
  h1="어떤 앱에서든 글자를 가리키면 번역됩니다",
  lead="화면 번역은 다른 앱 위에서 글자를 번역하는 무료 Android 앱입니다. 포인터를 단어, 문장, 문단 위로 끌어 멈추면 그 옆에 번역이 표시됩니다. 글자를 복사하거나 앱을 전환할 필요가 없습니다.",
  cap="앱에서 녹화한 화면입니다.",
  uses_h="이럴 때 사용합니다",
  uses=[("games","번역되지 않은 게임","메뉴와 퀘스트를 가리켜 번역합니다. 대사창에 영역을 고정하면 새 대사가 나올 때마다 번역합니다."),
        ("manga","번역되지 않은 만화와 웹툰","일본어 세로쓰기와 말풍선을 읽습니다. 말풍선을 하나씩 번역합니다."),
        ("chat","외국어 채팅","메시지를 번역하고, 내 언어로 답장을 입력하면 상대방의 언어로 번역합니다.")],
  facts_h="제품 정보",
  facts=[("가격","무료입니다. 짧은 동영상 광고 1편을 보면 앱을 닫을 때까지 번역할 수 있습니다. 구독이나 유료 버전은 없습니다."),
   ("번역 결과 언어","기본 Google 엔진에서 111개 언어를 지원합니다."),
   ("화면에서 읽는 글자","라틴 문자를 쓰는 언어, 중국어, 일본어, 한국어, 힌디어 등 데바나가리 문자 언어, 아랍어, 페르시아어, 우르두어, 러시아어, 우크라이나어, 벨라루스어, 불가리아어, 태국어입니다. 원문 언어는 자동으로 감지할 수 있습니다."),
   ("Claude 키가 필요한 언어","그리스어, 히브리어, 타밀어처럼 기기에서 읽지 못하는 문자입니다. Claude API 키를 등록하면 화면의 해당 부분을 이미지로 Claude에 보내 번역합니다."),
   ("번역 엔진","Google은 설정 없이 사용합니다. DeepL, OpenAI, Gemini, Claude는 본인의 API 키로 사용하며 요금은 해당 회사가 청구합니다."),
   ("번역 방식","단어, 문장, 문단, 영역 선택, 그리고 글자가 바뀔 때마다 다시 번역하는 고정 영역이 있습니다."),
   ("지원 기기","Android 8.0 이상입니다. iPhone용과 PC용은 없습니다.")],
  limits=["번역에는 인터넷 연결이 필요합니다. 글자를 읽는 과정만 기기에서 처리합니다.",
   "은행 앱이나 보호된 동영상처럼 화면 캡처를 막는 앱은 읽을 수 없습니다.",
   "번역은 작은 창에 표시됩니다. 화면의 원문을 번역문으로 바꾸어 그리지는 않습니다.",
   "장식 글꼴, 손글씨, 매우 작은 글자는 잘못 읽는 경우가 많습니다."],
  faq=[("글자를 복사하지 않고 화면을 번역하는 앱이 있나요?","Android에서는 가능합니다. 화면 번역은 가리킨 글자를 읽어 번역합니다. 선택할 수 없는 이미지와 게임 속 글자도 읽습니다."),
   ("화면이 외부로 전송되나요?","글자는 기기에서 인식하고, 인식한 글자를 사용자가 선택한 번역 엔진으로 보냅니다. 예외는 앱이 직접 읽지 못하는 언어를 Claude로 번역할 때이며, 이때는 화면에서 잘라 낸 이미지를 Claude로 보냅니다. 저희는 글자나 화면을 받는 서버를 운영하지 않습니다."),
   ("정말 무료인가요?","그렇습니다. 앱을 연 뒤 짧은 광고 1편을 보면 닫을 때까지 광고 없이 번역합니다. DeepL이나 AI 엔진을 연결하면 해당 회사의 요금이 발생할 수 있습니다."),
   ("소스 코드를 볼 수 있나요?","GitHub에 공개되어 있으며, 개인적 용도와 그 밖의 비상업적 용도로 사용할 수 있습니다.")]),
}

GAME = '<div class="mock game"><div class="pop"><b>この先は危険だ。準備はいいか？</b>{0}</div><div class="box"><small>{1}</small><br>この先は危険だ。<br>準備はいいか？</div></div>'
MANGA = '<div class="mock manga"><div class="pop"><b>明日、また会える？</b>{0}</div><div class="bub">明日、<br>また会える？</div></div>'
CHAT = '<div class="mock chat"><div class="in">明日の午後3時はどう？</div><div class="pop"><b>明日の午後3時はどう？</b>{0}</div><div class="me">いいよ、駅で会おう！</div></div>'

TOPICS = {
 "games": {
  "en": dict(title="How to translate Japanese, Chinese and Korean games on Android",
   meta="Translate untranslated Android games while you play. Point at menus and quests, or pin an area over the dialogue box with Screen Translate, a free app. Steps, languages and limits.",
   h1="How to translate a game while you play it on Android",
   lead="Use an app that reads the screen on top of the game. With Screen Translate you point at a menu or a line of dialogue to translate it, or pin an area over the dialogue box so that each new line is translated for you.",
   mock=GAME.format("It’s dangerous ahead. Are you ready?","ガイド"),
   steps=["Install Screen Translate and allow it to display over other apps and to capture the screen. On Android 14 or later, choose “Entire screen”.",
    "Open the game. On the floating menu bar, set the source language to the game’s language. A fixed language is faster than Auto.",
    "For menus, items and quests, choose Sentence or Paragraph mode, drag the pointer onto the text and hold it still.",
    "For story dialogue, choose Fixed Area, draw a box around the dialogue box and start. The area is translated again whenever its text changes."],
   limits=["A fixed area can cover at most half of the screen. Keep it tight around the dialogue box.",
    "Lines that change very quickly can be gone before the translation arrives.",
    "Pixel fonts and heavily decorated lettering are often misread.",
    "A few games block screen capture, and those can’t be read.",
    "It works on Android phones and tablets, not on consoles, PCs or iPhones."],
   faq=[("Which mode is best for a visual novel?","Fixed Area. Pin it over the text box once and keep tapping through the story."),
    ("Does it change the game’s files?","No. It reads the picture on the screen and draws its own window on top. It does not touch the game."),
    ("Can I get better wording for game dialogue?","With your own OpenAI, Gemini or Claude API key you can set the subject to Game and send the surrounding text as context.")]),
  "ko": dict(title="Android에서 일본어·중국어·영어 게임을 번역하는 방법",
   meta="번역되지 않은 Android 게임을 플레이하면서 번역하는 방법입니다. 무료 앱 화면 번역으로 메뉴를 가리키거나 대사창에 영역을 고정합니다. 사용 방법, 지원 언어, 한계를 설명합니다.",
   h1="Android 게임을 플레이하면서 번역하는 방법",
   lead="게임 위에서 화면을 읽는 앱을 사용하면 됩니다. 화면 번역에서는 메뉴나 대사를 가리켜 번역하거나, 대사창에 영역을 고정하여 새 대사가 나올 때마다 번역할 수 있습니다.",
   mock=GAME.format("이 앞은 위험해. 준비됐어?","ガイド"),
   steps=["화면 번역을 설치하고 다른 앱 위에 표시와 화면 캡처를 허용합니다. Android 14 이상에서는 “전체 화면”을 선택합니다.",
    "게임을 엽니다. 화면에 떠 있는 메뉴바에서 원문 언어를 게임의 언어로 지정합니다. 자동 감지보다 빠릅니다.",
    "메뉴, 아이템, 퀘스트는 문장 또는 문단 모드에서 포인터를 글자 위로 끌어 멈춥니다.",
    "스토리 대사는 고정 영역을 선택하고 대사창을 둘러싸도록 영역을 그린 뒤 시작합니다. 글자가 바뀔 때마다 다시 번역합니다."],
   limits=["고정 영역은 화면의 절반까지만 지정할 수 있습니다. 대사창에 맞게 작게 지정하세요.",
    "매우 빠르게 바뀌는 대사는 번역이 표시되기 전에 지나갈 수 있습니다.",
    "도트 글꼴과 장식이 많은 글자는 잘못 읽는 경우가 많습니다.",
    "화면 캡처를 막는 일부 게임은 읽을 수 없습니다.",
    "Android 휴대전화와 태블릿에서만 동작합니다. 콘솔, PC, iPhone은 지원하지 않습니다."],
   faq=[("비주얼 노벨에는 어떤 모드가 좋은가요?","고정 영역입니다. 대사창에 한 번 지정하면 이야기를 넘기는 동안 계속 번역합니다."),
    ("게임 파일을 변경하나요?","변경하지 않습니다. 화면에 보이는 그림을 읽고 그 위에 번역창을 표시할 뿐입니다."),
    ("게임 대사에 더 어울리는 번역을 얻을 수 있나요?","본인의 OpenAI, Gemini, Claude API 키를 등록하면 분야를 게임으로 지정하고 주변 글을 문맥으로 함께 보낼 수 있습니다.")])},
 "manga": {
  "en": dict(title="How to translate raw manga, manhwa and webtoons on Android",
   meta="Read raw manga, manhwa and webtoons on Android with Screen Translate, a free app that reads vertical Japanese and speech bubbles. Steps, best mode and limits.",
   h1="How to read raw manga, manhwa and webtoons on Android",
   lead="Open the page in your usual reader or browser and point at a speech bubble. Screen Translate reads the text in the picture, including vertical Japanese, and shows the translation beside it.",
   mock=MANGA.format("Can I see you again tomorrow?"),
   steps=["Install Screen Translate and allow it to display over other apps and to capture the screen. On Android 14 or later, choose “Entire screen”.",
    "Open the comic. On the floating menu bar, set the source language to Japanese, Korean or Chinese.",
    "Choose Paragraph mode, so that a whole bubble is translated together.",
    "Drag the pointer onto a bubble and hold it still. If bubbles sit close together, use Select Area and draw a box around one."],
   limits=["It translates one bubble at a time, not the whole page at once.",
    "It does not erase the original text or redraw the page.",
    "Hand-drawn sound effects and decorative lettering are often misread.",
    "Zoom in on small text before you point at it."],
   faq=[("Does it read vertical Japanese text?","Yes. It handles vertical lines read from right to left."),
    ("Does it work with any reader app?","It works on top of any app or web page that allows screen capture. Readers that block screenshots can’t be read."),
    ("How do I get more natural dialogue?","Use Paragraph mode first. With your own OpenAI, Gemini or Claude API key you can also set the subject to Comic and send the surrounding text as context.")]),
  "ko": dict(title="Android에서 일본 만화와 해외 웹툰을 번역하는 방법",
   meta="번역되지 않은 일본 만화와 해외 웹툰을 Android에서 읽는 방법입니다. 무료 앱 화면 번역은 일본어 세로쓰기와 말풍선을 읽습니다. 사용 방법과 한계를 설명합니다.",
   h1="번역되지 않은 만화와 웹툰을 Android에서 읽는 방법",
   lead="평소에 쓰는 뷰어나 브라우저에서 만화를 열고 말풍선을 가리키면 됩니다. 화면 번역은 그림 속의 글자를 읽고 그 옆에 번역을 표시합니다. 일본어 세로쓰기도 읽습니다.",
   mock=MANGA.format("내일 또 만날 수 있어?"),
   steps=["화면 번역을 설치하고 다른 앱 위에 표시와 화면 캡처를 허용합니다. Android 14 이상에서는 “전체 화면”을 선택합니다.",
    "만화를 엽니다. 화면에 떠 있는 메뉴바에서 원문 언어를 일본어, 중국어, 영어 등으로 지정합니다.",
    "문단 모드를 선택합니다. 말풍선 전체를 한 번에 번역합니다.",
    "포인터를 말풍선 위로 끌어 멈춥니다. 말풍선이 서로 붙어 있으면 영역 선택으로 하나만 둘러쌉니다."],
   limits=["말풍선을 하나씩 번역합니다. 한 쪽 전체를 한꺼번에 번역하지는 않습니다.",
    "원문을 지우거나 그림을 다시 그리지 않습니다.",
    "손으로 그린 효과음과 장식 글자는 잘못 읽는 경우가 많습니다.",
    "작은 글자는 확대한 뒤 가리키세요."],
   faq=[("일본어 세로쓰기를 읽나요?","읽습니다. 오른쪽에서 왼쪽으로 이어지는 세로 줄을 처리합니다."),
    ("모든 만화 앱에서 동작하나요?","화면 캡처를 허용하는 앱과 웹페이지에서 동작합니다. 캡처를 막는 뷰어는 읽을 수 없습니다."),
    ("대사를 더 자연스럽게 번역하려면 어떻게 하나요?","먼저 문단 모드를 사용하세요. 본인의 OpenAI, Gemini, Claude API 키를 등록하면 분야를 만화로 지정하고 주변 글을 문맥으로 함께 보낼 수 있습니다.")])},
 "chat": {
  "en": dict(title="How to translate chat messages and reply in another language on Android",
   meta="Translate messages inside WhatsApp, Telegram, LINE, Discord and other chat apps on Android, then write a reply in the other person’s language with Screen Translate. Free.",
   h1="How to chat in a language you don’t speak",
   lead="Point at a message to read it in your language. Then tap reply, type your answer in your own language, and Screen Translate turns it into theirs. You copy it, paste it into the chat and send it yourself.",
   mock=CHAT.format("How about 3 p.m. tomorrow?"),
   steps=["Install Screen Translate and allow it to display over other apps and to capture the screen. On Android 14 or later, choose “Entire screen”.",
    "Open the conversation and choose Sentence or Paragraph mode on the floating menu bar.",
    "Drag the pointer onto a message and hold it still to read the translation.",
    "Tap the reply icon on the translation window and type your answer. Tap copy, paste it into the chat and send."],
   limits=["It does not send messages for you and it does not translate a chat automatically.",
    "Chats that block screenshots can’t be read.",
    "Slang, jokes and abbreviations can come out wrong. Check anything important with the other person.",
    "The message you translate is sent to the translation engine you chose. Keep that in mind for private conversations."],
   faq=[("Which chat apps does it work with?","Any app that allows screen capture, for example WhatsApp, Telegram, LINE, WeChat, KakaoTalk, Messenger and Discord. It is not connected to these services."),
    ("Does the other person need the app?","No. They receive an ordinary message in their own language."),
    ("Can it read messages aloud?","Yes. Tap the speaker icon on the translation window.")]),
  "ko": dict(title="Android에서 외국어 채팅을 번역하고 답장하는 방법",
   meta="WhatsApp, Telegram, LINE, Discord 등 채팅 앱의 메시지를 Android에서 번역하고 상대방의 언어로 답장하는 방법입니다. 무료 앱 화면 번역을 사용합니다.",
   h1="모르는 언어로 채팅하는 방법",
   lead="메시지를 가리키면 내 언어로 번역됩니다. 답장 버튼을 누르고 내 언어로 입력하면 상대방의 언어로 번역됩니다. 번역된 답장을 복사하여 채팅창에 붙여넣고 직접 전송합니다.",
   mock=CHAT.format("내일 오후 3시는 어때?"),
   steps=["화면 번역을 설치하고 다른 앱 위에 표시와 화면 캡처를 허용합니다. Android 14 이상에서는 “전체 화면”을 선택합니다.",
    "대화를 열고 화면에 떠 있는 메뉴바에서 문장 또는 문단 모드를 선택합니다.",
    "포인터를 메시지 위로 끌어 멈추면 번역이 표시됩니다.",
    "번역창의 답장 아이콘을 누르고 답장을 입력합니다. 복사를 누르고 채팅창에 붙여넣어 전송합니다."],
   limits=["메시지를 대신 전송하지 않으며, 대화 전체를 자동으로 번역하지도 않습니다.",
    "화면 캡처를 막는 대화는 읽을 수 없습니다.",
    "속어, 농담, 줄임말은 잘못 번역될 수 있습니다. 중요한 내용은 상대방에게 확인하세요.",
    "번역하는 메시지는 선택한 번역 엔진으로 전송됩니다. 사적인 대화에서는 이 점을 고려하세요."],
   faq=[("어떤 채팅 앱에서 동작하나요?","화면 캡처를 허용하는 앱이면 됩니다. 예를 들어 WhatsApp, Telegram, LINE, WeChat, 카카오톡, Messenger, Discord가 있습니다. 이 서비스들과 제휴한 앱은 아닙니다."),
    ("상대방도 앱을 설치해야 하나요?","필요하지 않습니다. 상대방은 자신의 언어로 된 일반 메시지를 받습니다."),
    ("메시지를 소리로 들을 수 있나요?","번역창의 스피커 아이콘을 누르면 읽어 줍니다.")])},
}

def url(lang, topic=""):
    return PATH + ("ko/" if lang == "ko" else "") + (topic + "/" if topic else "")

def items(xs):
    return "".join("<li>%s</li>" % x for x in xs)

def page(lang, topic):
    u, home = UI[lang], HOME[lang]
    d = TOPICS[topic][lang] if topic else home
    other = "en" if lang == "ko" else "ko"
    guide = PATH + "guide/" + ("ko/" if lang == "ko" else "")
    cur = lambda t: ' aria-current="page"' if t == topic else ""
    nav = "".join('<a href="%s"%s>%s</a>' % (url(lang, t), cur(t), n) for t, n in zip(TOPICS, u["nav"]))
    app = {"@context": "https://schema.org", "@type": "SoftwareApplication", "name": "Screen Translate: OCR & Live",
           "operatingSystem": "Android 8.0+", "applicationCategory": "UtilitiesApplication", "description": home["meta"],
           "url": SITE + url(lang), "downloadUrl": STORE, "offers": {"@type": "Offer", "price": "0", "priceCurrency": "USD"},
           "publisher": {"@type": "Organization", "name": "BoxBee Corp.", "url": SITE + "/"}}
    if topic:
        fig = '<figure>%s<figcaption>%s</figcaption></figure>' % (d["mock"], u["demo"])
        mid = "<section><div><h2>%s</h2><ol>%s</ol></div></section>" % (u["steps"], items(d["steps"]))
    else:
        fig = ('<figure><video class="shot" muted autoplay loop playsinline poster="%smedia/demo.jpg" src="%smedia/demo.mp4" width="880" height="672"></video>'
               '<figcaption>%s</figcaption></figure>') % (PATH, PATH, d["cap"])
        mid = "<section><div><h2>%s</h2><div class=\"uses\">%s</div></div></section>" % (d["uses_h"], "".join(
            '<div><h3><a href="%s">%s</a></h3><p>%s</p></div>' % (url(lang, t), h, p) for t, h, p in d["uses"]))
        mid += "<section><div><h2>%s</h2><table>%s</table></div></section>" % (d["facts_h"], "".join(
            '<tr><th scope="row">%s</th><td>%s</td></tr>' % f for f in d["facts"]))
    more = ""
    if topic:
        more = "<section><div><h2>%s</h2><div class=\"uses\">%s</div></div></section>" % (u["more"], "".join(
            '<div><h3><a href="%s">%s</a></h3><p>%s</p></div>' % (url(lang, t), h, p) for t, h, p in home["uses"] if t != topic))
    credit = "" if topic else ('<p>Photo in the video by Sébastien Bertrand, <a href="https://commons.wikimedia.org/wiki/File:%E3%83%99%E3%83%83%E3%83%88%E3%81%A7%E3%81%AF%E7%A6%81%E7%85%99%E3%81%A7%E3%81%99_(1232382986).jpg">CC BY 2.0</a>, cropped.</p>')
    return f"""<!DOCTYPE html>
<html lang="{lang}">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>{d['title']}</title>
<meta name="description" content="{d['meta']}">
<link rel="canonical" href="{SITE}{url(lang, topic)}">
<link rel="alternate" hreflang="en" href="{SITE}{url('en', topic)}">
<link rel="alternate" hreflang="ko" href="{SITE}{url('ko', topic)}">
<link rel="alternate" hreflang="x-default" href="{SITE}{url('en', topic)}">
<link rel="icon" href="{PATH}media/icon.png">
<meta property="og:type" content="website">
<meta property="og:title" content="{d['title']}">
<meta property="og:description" content="{d['meta']}">
<meta property="og:url" content="{SITE}{url(lang, topic)}">
<meta property="og:image" content="{BASE}media/demo.jpg">
<script type="application/ld+json">{json.dumps(app, ensure_ascii=False)}</script>
<style>{CSS}</style>
</head>
<body>
<nav><div><a class="brand" href="{url(lang)}"><img src="{PATH}media/icon.png" alt="" width="32" height="32">{u['name']}</a>{nav}<a href="{guide}">{u['nav'][3]}</a><a href="{url(other, topic)}" lang="{other}" hreflang="{other}">{u['other']}</a></div></nav>
<main>
<section class="hero"><div><div><h1>{d['h1']}</h1><p>{d['lead']}</p><a class="btn" href="{STORE}">{u['get']}</a><p class="note">{u['need']}</p></div>{fig}</div></section>
{mid}
<section><div><h2>{u['limits']}</h2><ul>{items(d['limits'])}</ul></div></section>
<section><div><h2>{u['faq']}</h2><dl>{''.join('<dt>%s</dt><dd>%s</dd>' % q for q in d['faq'])}</dl></div></section>
{more}
</main>
<footer><div><p>{u['upd']}</p>{credit}<p>© 2026 BoxBee Corp. · <a href="{SITE}/privacy.html">{u['privacy']}</a> · <a href="https://github.com/AidanPark/screen-translator">{u['src']}</a></p></div></footer>
</body>
</html>
"""

def main():
    urls = []
    for lang in ("en", "ko"):
        for topic in [""] + list(TOPICS):
            rel = url(lang, topic)[len(PATH):]
            os.makedirs(os.path.join(ROOT, rel), exist_ok=True)
            with open(os.path.join(ROOT, rel, "index.html"), "w", encoding="utf-8") as f:
                f.write(page(lang, topic))
            urls.append(BASE + rel)
    urls += [BASE + "guide/"] + [BASE + "guide/%s/" % g for g in GUIDE_LANGS]
    with open(os.path.join(ROOT, "sitemap.xml"), "w", encoding="utf-8") as f:
        f.write('<?xml version="1.0" encoding="UTF-8"?>\n<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">\n'
                + "".join("  <url><loc>%s</loc></url>\n" % u for u in urls) + "</urlset>\n")
    print("wrote", len(urls), "urls")

if __name__ == "__main__":
    main()
