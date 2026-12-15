# 새 계통 그림 프롬프트 (0.36)

캐릭터 스프라이트 프롬프트 전체(어족 성장 단계별 포함)는 `hero_sprite_prompts.txt`, 요족 일러스트는 `yao_splash_prompts.txt`에 텍스트로 정리되어 있습니다.

불수, 귀수, 요족의 일곱 종족에 쓸 프롬프트입니다. 그림마다 프롬프트 하나씩입니다.
기존 네 직업 그림과 같은 규칙으로 맞췄습니다.

**캐릭터 그림** (`hero_art/<이름>/front.png`, `attack.png`)
- 1024px 정사각형 그림입니다.
- 도트 한 칸이 약 32px인 픽셀 아트입니다(32 x 32 그리드 정도).
- 배경은 무늬 없는 회색 한 색입니다.
- front: 정면을 보고 서 있는 대기 자세입니다.
- attack: 오른쪽을 보는 옆모습 공격 자세입니다.
- 무기는 빼고, 몸이 바닐라 영웅(12 x 15 도트)과 비슷한 비율이 되게 합니다. 머리가 큰 2.5등신 정도입니다.

**선택 화면 일러스트** (`splash_art/<이름>.png`)
- 16:9 가로 그림입니다.
- 인물은 왼쪽 또는 가운데에 둡니다. 세로 화면에서는 인물이 있는 쪽이 잘려 보입니다(`HeroClass.splashFocus`).
- 아래쪽 1/4에는 직업 설명 글자가 겹치므로 어둡고 단순하게 둡니다.

그림을 주시면 스크립트로 시트와 스플래시를 만들어 넣겠습니다.
- 불수, 귀수: 지금의 임시 그림을 바로 바꿉니다.
- 요족 종족: 종족별 시트를 쓰는 코드를 그림이 오면 함께 넣겠습니다. 지금은 모든 요족이 같은 그림을 씁니다.

공통 꼬리말입니다. 모든 캐릭터 프롬프트 끝에 붙입니다.

> pixel art, chunky 32x32 grid, crisp hard pixel edges, no anti-aliasing, limited palette, full body, centered, flat plain grey background, no text, no frame, no shadow on the ground

---

## 1. 불수 (불문 수사) — `buddhist`

**컨셉**
- 젊은 무승입니다. 금강신과 불광을 씁니다.
- 색: 삭발, 주황·황토 가사, 붉은 띠, 목에 굵은 염주, 맨발에 짚신.
- 주먹 수련을 하므로 손목에 붕대를 감습니다.
- 등 뒤에 옅은 금빛 원광을 둡니다.

**front**

> chibi young buddhist warrior monk, shaved head with small incense burn dots, calm closed eyes, saffron and ochre kasaya robe over one shoulder, red sash, large dark wooden prayer beads around the neck, wrapped forearms, straw sandals, palms pressed together in prayer, faint golden halo ring behind the head, standing facing the viewer, idle pose, xianxia buddhist cultivator, + 꼬리말

**attack**

> same chibi buddhist warrior monk seen from the side facing right, stepping forward and thrusting an open palm strike, a golden translucent buddha palm print bursting from the hand, robe sleeve flaring, prayer beads swinging, + 꼬리말

**일러스트**

> wide 16:9 xianxia illustration, a young buddhist warrior monk in saffron kasaya meditating on a stone ledge before a mountain temple at dawn, enormous translucent golden buddha silhouette rising behind him, falling ginkgo leaves, bronze temple bell, mist over pine-covered cliffs, warm gold and deep blue palette, character on the left third, dark simple lower quarter, painterly anime style, no text

---

## 2. 귀수 (귀도 수사) — `ghost`

**컨셉**
- 혼을 부리는 음산한 수사입니다.
- 색: 창백한 피부, 길게 늘어진 검은 머리, 검푸른 장포, 소매에 흰 종이 부적, 허리에 혼등(작은 청록 등롱).
- 발밑에 청록 귀화가 맴돕니다.

**front**

> chibi pale ghost cultivator, long loose black hair covering one eye, gaunt pale face, dark teal and black layered robe with tattered hems, white paper talismans hanging from the sleeves, small glowing cyan soul lantern at the waist, two tiny cyan will-o-wisps floating near the feet, standing facing the viewer, idle pose, eerie xianxia ghost path cultivator, + 꼬리말

**attack**

> same chibi ghost cultivator seen from the side facing right, sweeping one arm forward, a screaming translucent cyan ghost skull flying out of the sleeve, talismans fluttering, hair whipping back, + 꼬리말

**일러스트**

> wide 16:9 xianxia illustration, a pale ghost cultivator with long black hair and a dark teal robe standing on a misty graveyard hill under a huge cold moon, holding a cyan soul lantern, a procession of translucent ghosts winding behind him, paper money blowing in the wind, crooked tombstones and dead trees, cyan and violet on near-black palette, character in the center-left, dark simple lower quarter, painterly anime style, no text

---

## 3. 요족 종족

종족마다 그림 세 장(front, attack, 일러스트)씩입니다. 모두 인간형에 종족 특징을 더한 수사입니다. 짐승 그 자체가 아닙니다.

### 3-1. 요호족 (여우) — `yao_fox`

**front**

> chibi fox-clan yao cultivator girl, fox ears, several fluffy white-tipped orange fox tails fanned behind, amber slit eyes, red and white layered hanfu with long sleeves, small blue fox-fire flame floating over one palm, standing facing the viewer, idle pose, + 꼬리말

**attack**

> same chibi fox-clan cultivator seen from the side facing right, flinging a swirl of blue fox fire from the sleeve, tails flared, + 꼬리말

**일러스트**

> wide 16:9 xianxia illustration, a fox-clan yao cultivator with nine flowing orange tails sitting on a torii-like red shrine gate in a moonlit bamboo forest, blue fox fires drifting around, charming sly smile, red and white robes, orange and blue palette, character on the left, dark simple lower quarter, painterly anime style, no text

### 3-2. 충족 (곤충) — `yao_insect`

**front**

> chibi insect-clan yao cultivator, short dark green hair with two thin antennae, iridescent beetle-shell shoulder plates, translucent dragonfly wings folded behind, dark green and black robe with chitin segments, tiny glowing gu insects circling, standing facing the viewer, idle pose, + 꼬리말

**attack**

> same chibi insect-clan cultivator seen from the side facing right, wings spread, thrusting a hand that releases a stream of poison-green glowing insects, + 꼬리말

**일러스트**

> wide 16:9 xianxia illustration, an insect-clan yao cultivator with translucent dragonfly wings and beetle-shell armor standing in a giant mossy jungle at night, swarms of glowing green and gold insects spiraling around, huge silk cocoons hanging from trees, green and gold on dark palette, character on the left, dark simple lower quarter, painterly anime style, no text

### 3-3. 어족 (잉어 → 용) — `yao_carp`

**컨셉**
- 경지에 따라 모습이 바뀝니다(`carpStage` 0..3).
- 캐릭터 그림은 0단계(잉어) 한 벌을 우선 받습니다. 여유가 되면 3단계(용)도 받습니다.

**front (0단계)**

> chibi carp-clan yao cultivator boy, orange and white koi scale patches on cheeks and forearms, fin-like ear frills, long flowing koi fin sleeves, red-gold and white robe with wave patterns, holding a small water orb, standing facing the viewer, idle pose, + 꼬리말

**front_dragon (3단계, 선택)**

> chibi dragon-clan cultivator grown from a carp, small golden dragon horns, golden whiskers, golden scales along the neck and arms, red-gold robe with cloud patterns, a short dragon tail, standing facing the viewer, idle pose, + 꼬리말

**attack**

> same chibi carp-clan cultivator seen from the side facing right, breathing a curling torrent of water from the mouth, sleeves billowing like fins, + 꼬리말

**일러스트**

> wide 16:9 xianxia illustration, a carp-clan yao cultivator leaping up a colossal waterfall toward a glowing dragon gate in the clouds, his shadow on the water already shaped like a dragon, golden koi leaping around him, spray and rainbows, red-gold and turquoise palette, character in the center-left, dark simple lower quarter, painterly anime style, no text

**일러스트 (성장 단계별 네 장)**: 잉어 / 교룡 / 용 / 진룡 → `yao_carp_0..3.png`, 프롬프트는 `yao_splash_prompts.txt`.

### 3-4. 사신수족 — `yao_azure`, `yao_tiger`, `yao_phoenix`, `yao_tortoise`

**청룡 (front)**

> chibi azure-dragon-clan cultivator, teal dragon horns, azure scales on the cheeks, long teal hair, jade green and azure robe with dragon cloud patterns, holding a short spear, standing facing the viewer, idle pose, + 꼬리말

**청룡 (attack)**

> same chibi azure-dragon-clan cultivator seen from the side facing right, thrusting a spear wrapped in a spiraling green wind dragon, + 꼬리말

**백호 (front)**

> chibi white-tiger-clan cultivator, white tiger ears, white hair with black stripes, fierce golden eyes, silver-white armored robe with black stripe trim, holding a saber, standing facing the viewer, idle pose, + 꼬리말

**백호 (attack)**

> same chibi white-tiger-clan cultivator seen from the side facing right, slashing a saber that leaves a white tiger-claw shaped arc of metal qi, + 꼬리말

**주작 (front)**

> chibi vermilion-bird-clan cultivator, crimson and gold feathered hair crest, phoenix feather cloak, vermilion robe with flame patterns, small flames at the hems, standing facing the viewer, idle pose, + 꼬리말

**주작 (attack)**

> same chibi vermilion-bird-clan cultivator seen from the side facing right, sweeping the feather cloak like a wing and throwing a crescent of phoenix fire, + 꼬리말

**현무 (front)**

> chibi black-tortoise-clan cultivator, sturdy build, dark green-black hexagonal shell-patterned armor on the back and shoulders, a small black snake coiled around one arm, dark blue robe, standing facing the viewer, idle pose, + 꼬리말

**현무 (attack)**

> same chibi black-tortoise-clan cultivator seen from the side facing right, slamming a fist forward behind a glowing hexagonal water shield while the arm snake strikes, + 꼬리말

**일러스트 (한 장)**

네 종족이 같은 선택지를 공유하면 이 한 장으로 씁니다.

> wide 16:9 xianxia illustration, the four sacred beast clan cultivators standing back to back on a floating stone altar above the clouds: an azure dragon youth with a spear (east), a white tiger warrior with a saber (west), a vermilion bird maiden with a flaming feather cloak (south), a black tortoise guardian with a hexagonal shield and snake (north), giant translucent spirits of the azure dragon, white tiger, vermilion bird and black tortoise circling behind them, teal, silver, crimson and deep blue accents, characters in the center, dark simple lower quarter, painterly anime style, no text

**일러스트 (종족별 네 장)** — `splash_art/yao_azure.png`, `yao_tiger.png`, `yao_phoenix.png`, `yao_tortoise.png`

청룡:

> wide 16:9 xianxia illustration, an azure-dragon-clan yao cultivator with teal dragon horns and long teal hair, in a jade green and azure robe, standing on a cliff-top pine above an eastern bamboo forest, thrusting a spear upward into a storm, a colossal translucent azure dragon coiling through the thunderclouds behind him, wind tearing bamboo leaves into spirals, spring rain, teal, jade green and silver-white palette, character on the left third, dark simple lower quarter, painterly anime style, no text

백호:

> wide 16:9 xianxia illustration, a white-tiger-clan yao cultivator with white tiger ears and black-striped white hair, in silver-white armored robes, crouched on a jagged western rock peak, saber drawn and gleaming, a giant translucent white tiger roaring behind him with the evening star of slaughter shining above, autumn maple leaves and falling metal sparks on the wind, silver, white and blood-orange palette, character on the left third, dark simple lower quarter, painterly anime style, no text

주작:

> wide 16:9 xianxia illustration, a vermilion-bird-clan yao cultivator with a crimson and gold feathered crest, wrapped in a flaming phoenix feather cloak, rising from a southern volcano caldera at sunset, arms spread like wings, a huge translucent vermilion bird of fire spreading its wings behind her, embers and glowing ash rising, lava rivers far below, crimson, gold and deep purple palette, character in the center-left, dark simple lower quarter, painterly anime style, no text

현무:

> wide 16:9 xianxia illustration, a black-tortoise-clan yao cultivator with dark hexagonal shell-patterned armor and a black snake coiled around one arm, standing firm on an ice floe of a frozen northern sea at night, a glowing hexagonal water shield raised before him, a gigantic translucent black tortoise entwined with a serpent rising from the dark waves behind, aurora and cold stars overhead, deep navy, black-green and pale cyan palette, character on the left third, dark simple lower quarter, painterly anime style, no text

넷을 같은 결로 맞추려면 네 장 모두 같은 세션에서 차례로 만들고, 두 번째부터는 "same art style as the previous image"를 앞에 붙이면 좋습니다.
