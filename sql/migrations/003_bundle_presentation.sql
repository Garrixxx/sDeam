-- 2026-12-11 展示文案局部修正；先备份，不运行reset/catalog初始化。
USE `sdeam`;
START TRANSACTION;
UPDATE product SET name='赛博朋克 2077：终极版',short_description='包含《赛博朋克 2077》与资料片《往日之影》，一次体验夜之城的完整冒险。',detailed_description='## 赛博朋克 2077：终极版\n\n包含《赛博朋克 2077》与资料片《往日之影》，一次体验夜之城的完整冒险。\n\n### 此组合包包含\n\n- 赛博朋克 2077\n- 《赛博朋克 2077：往日之影》\n\n组合包价格按组成商品原价合计应用本包优惠，不叠加单品折扣。\n\n此组合由本站编排；具体内容以上述清单为准。' WHERE product_id=1046 AND product_type="BUNDLE";
UPDATE product SET name='艾尔登法环：黄金树幽影版',short_description='包含《艾尔登法环》本体与《黄金树幽影》扩展内容，探索交界地与幽影之地。',detailed_description='## 艾尔登法环：黄金树幽影版\n\n包含《艾尔登法环》本体与《黄金树幽影》扩展内容，探索交界地与幽影之地。\n\n### 此组合包包含\n\n- 艾尔登法环\n- 艾尔登法环 黄金树幽影\n\n组合包价格按组成商品原价合计应用本包优惠，不叠加单品折扣。\n\n此组合由本站编排；具体内容以上述清单为准。' WHERE product_id=1047 AND product_type="BUNDLE";
UPDATE product SET name='RimWorld：皇权与文化组合包',short_description='包含 RimWorld 本体、皇权和文化两个扩展，拓展殖民地的统治与信仰故事。',detailed_description='## RimWorld：皇权与文化组合包\n\n包含 RimWorld 本体、皇权和文化两个扩展，拓展殖民地的统治与信仰故事。\n\n### 此组合包包含\n\n- 边缘世界 RimWorld\n- RimWorld - 皇权\n- RimWorld - 文化\n\n组合包价格按组成商品原价合计应用本包优惠，不叠加单品折扣。\n\n此组合由本站编排；具体内容以上述清单为准。' WHERE product_id=1048 AND product_type="BUNDLE";
UPDATE product SET name='Monster Hunter World: Iceborne 大师版',short_description='包含 Monster Hunter: World 本体与 Iceborne 扩展，开启新大陆与冰原的狩猎旅程。',detailed_description='## Monster Hunter World: Iceborne 大师版\n\n包含 Monster Hunter: World 本体与 Iceborne 扩展，开启新大陆与冰原的狩猎旅程。\n\n### 此组合包包含\n\n- Monster Hunter: World\n- Monster Hunter World: Iceborne\n\n组合包价格按组成商品原价合计应用本包优惠，不叠加单品折扣。\n\n此组合由本站编排；具体内容以上述清单为准。' WHERE product_id=1049 AND product_type="BUNDLE";
COMMIT;
