# 상계 타일 프롬프트 (0.24.9 이후, 주인님이 한 칸씩 뽑을 그림)

모든 프롬프트 끝에 아래 [공통 스타일]을 붙인다. 그림은 이 폴더에 `<파일명>.png`로 넣으면 스크립트가 16x16으로 줄여
상계 타일 시트를 만든다. 벽 윗면/모서리, 문틀, 낭떠러지 가장자리, 물가 테두리 같은 조각은 그림에서 잘라 만든다.

[공통 스타일]
, 16x16 pixel art game tile for a top-down roguelike (Shattered Pixel Dungeon style), exactly a 16 by 16 grid of square
pixels upscaled with crisp nearest-neighbor edges, no anti-aliasing, no blur, limited palette, Chinese xianxia celestial
heaven realm theme: white jade, pale gold trims, soft cloud motifs, faint lavender and sky-blue highlights, light coming
from the top-left, single tile only, centered, no text, no border, no watermark, no sparkle icon

투명이 필요한 물건(★)은 "on a flat pure green #00FF00 background" 를 덧붙인다.

## 바닥
1. floor_a: seamless tileable floor tile of polished white jade paving slabs with thin pale-gold seams, seen straight from above
2. floor_b: same white jade paving as floor_a but with a small faint cloud swirl engraved in one slab, seamless tileable, top-down
3. floor_c: same white jade paving as floor_a with a few hairline cracks and a tiny chipped corner, seamless tileable, top-down
4. floor_sp: special ceremonial floor tile, white jade inlaid with a gold bagua octagon pattern glowing faintly, top-down, seamless edges
5. embers: white jade floor scorched by heavenly tribulation fire, glowing violet-gold ember cracks and ash, top-down, seamless edges
6. grass: white jade floor with short immortal herb grass growing between slabs, tiny glowing pale-blue flowers, top-down, seamless edges
7. high_grass: dense tall immortal spirit grass covering the tile, jade-green blades with silver tips and small glowing flowers, top-down
8. high_grass_cut: the same tall spirit grass trampled and bent flat, top-down

## 벽
9. wall_face: front face of a celestial palace wall seen from a 3/4 top-down view, white jade bricks with a gold band along the top edge, the tile is the vertical wall face only
10. wall_face_deco: same wall face as wall_face but with a carved auspicious cloud relief panel in the middle
11. wall_face_deco2: same wall face as wall_face but with a small round window of gold lattice showing soft light
12. wall_top: top surface of the same celestial palace wall seen from above, white jade coping stones with a thin gold edge line, seamless tileable
13. bookshelf: wall face holding a shelf of bound bamboo and jade scroll slips with red silk tags, 3/4 top-down view
14. bookshelf_2: same as bookshelf but with a few scrolls missing and one jade slip lying sideways

## 문과 계단
15. door_closed: closed double door of red lacquered wood with gold studs and a cloud-shaped gold handle, set in a white jade frame, 3/4 top-down view
16. door_open: the same red lacquered double door swung open, dark opening with faint golden light inside, 3/4 top-down view
17. door_locked: the same closed red lacquered door with a heavy gold padlock shaped like a coin, 3/4 top-down view
18. door_crystal: a sealed doorway closed by a translucent sky-blue crystal barrier with talisman runes, 3/4 top-down view
19. barricade: a burnable barricade of tied spirit-bamboo poles with paper talismans, blocking a doorway, 3/4 top-down view
20. stairs_up (입구): white jade staircase going up into drifting clouds, seen from above, gold-edged steps
21. stairs_down (출구): white jade staircase descending into a swirl of clouds, seen from above, gold-edged steps
22. stairs_down_sealed (봉인된 출구): the descending cloud staircase covered by a glowing gold seal formation circle

## 물과 낭떠러지
23. water: seamless tileable water texture of a celestial spirit spring, pale cyan glowing water with soft ripples, top-down
24. chasm: seamless tileable view down into an endless sea of clouds far below, pale gold and lavender clouds with depth, top-down
25. chasm_edge: the broken edge of a white jade floor where it drops into the sea of clouds, edge along the top of the tile, top-down

## 물건 (★ 초록 배경)
26. statue ★: small stone statue of a robed immortal sage with long sleeves standing on a round base, white jade, 3/4 top-down view
27. statue_beast ★: small white jade statue of a qilin beast sitting on a base, 3/4 top-down view
28. pedestal ★: lotus-shaped white jade pedestal with gold petal edges, empty top, 3/4 top-down view
29. well ★: round spirit well of white jade with glowing pale-cyan water inside, 3/4 top-down view
30. well_empty ★: the same round jade well but dry and dark inside, 3/4 top-down view
31. alchemy_pot ★: bronze three-legged pill furnace (dan furnace) with gold cloud ornaments and faint smoke, 3/4 top-down view
32. sign ★: small stone stele tablet with carved unreadable glyphs on a turtle base, 3/4 top-down view
