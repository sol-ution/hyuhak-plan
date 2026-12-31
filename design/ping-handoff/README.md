# ping — 디자인 에셋

Figma가 원본입니다. 이 폴더는 코드에서 바로 쓰는 것만 담습니다.
https://www.figma.com/design/swhVRulPxVqi9fniJggape/

```
logo/     로고 SVG. 단색 #14221F, 배경 위에 올릴 땐 fill만 교체
          logo-ping-lockup.svg  마크 + 워드마크 가로 조합
          logo-ping-mark.svg    마크만 (파비콘, 앱 아이콘)
icons/    아이콘 SVG
tokens.css  컬러·타이포·반경·간격
```

## 쓰는 법

```css
@import "./design/tokens.css";
```

## 규칙

- 워드마크는 패스로 변환돼 있습니다. Poppins 웹폰트 받을 필요 없습니다.
- 흰 글씨를 `--aqua-400` 위에 올리면 대비가 안 나옵니다. 브랜드색 버튼 글자는 `--ink`.
- 타이포는 10단계로 고정했습니다. 여기 없는 크기가 필요하면 디자인에서 먼저 정합니다.
- 시안 PNG는 이 폴더에 두지 않습니다. 자주 바뀌고 용량이 큽니다. Figma 링크를 보세요.

## 바꿀 때

Figma에서 수정 → export → 이 폴더에 덮어쓰기 → PR.
파일명은 유지합니다. import 경로가 깨집니다.
