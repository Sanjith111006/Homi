-- System recipe library (FR-COOK-02, ADR 0007 / PRD D8 = A): 64 hand-written recipes,
-- about 60% Indian plus Indo-Chinese, Italian, Mexican and Continental.
-- Runs after R__seed_ingredients (alphabetical order). Recipes are upserted by seed_key; each
-- seeded recipe's ingredient list is replaced as a whole (DATABASE.md §11.4). Never deletes recipes.
-- Every recipe ingredient unit must be convertible to the ingredient's canonical unit
-- (FR-PAN-03); SeedDataIntegrationTest checks this.

CREATE TEMP TABLE seed_recipes (
    seed_key     text PRIMARY KEY,
    name         text NOT NULL,
    description  text NOT NULL,
    cuisine      text NOT NULL,
    diet         text NOT NULL,
    meal_types   text[] NOT NULL,
    prep_minutes smallint NOT NULL,
    difficulty   text NOT NULL,
    servings     smallint NOT NULL,
    steps        text[] NOT NULL
) ON COMMIT DROP;

CREATE TEMP TABLE seed_recipe_ingredients (
    recipe_key     text NOT NULL,
    ingredient_key text NOT NULL,
    quantity       numeric(12,3) NOT NULL,
    unit           text NOT NULL,
    is_essential   boolean NOT NULL,
    PRIMARY KEY (recipe_key, ingredient_key)
) ON COMMIT DROP;

INSERT INTO seed_recipes (seed_key, name, description, cuisine, diet, meal_types, prep_minutes, difficulty, servings, steps) VALUES
-- Indian
('dal_tadka', 'Dal Tadka', 'Everyday yellow lentils finished with a sizzling cumin and garlic tempering.', 'INDIAN', 'VEGETARIAN', '{LUNCH,DINNER}', 35, 'EASY', 4, ARRAY[
    'Rinse the toor dal and pressure-cook it with turmeric, salt and three cups of water for four whistles.',
    'Heat half the ghee, add cumin seeds, then onion, ginger, garlic and green chilli; fry until golden.',
    'Add tomato and red chilli powder and cook until soft.',
    'Pour in the cooked dal, simmer for five minutes and adjust the consistency with hot water.',
    'Heat the remaining ghee, pour it over the dal and garnish with coriander leaves.']),
('jeera_rice', 'Jeera Rice', 'Fluffy basmati rice tempered with cumin seeds and bay leaf.', 'INDIAN', 'VEGAN', '{LUNCH,DINNER}', 25, 'EASY', 3, ARRAY[
    'Rinse the rice and soak it for fifteen minutes, then drain.',
    'Heat oil, add cumin seeds and bay leaf and let them crackle.',
    'Add the rice and stir gently for a minute.',
    'Add water and salt, cover and cook on low heat until the water is absorbed.',
    'Rest for five minutes and fluff with a fork.']),
('paneer_butter_masala', 'Paneer Butter Masala', 'Soft paneer cubes in a rich, mildly sweet tomato and cashew gravy.', 'INDIAN', 'VEGETARIAN', '{LUNCH,DINNER}', 40, 'MEDIUM', 4, ARRAY[
    'Cook tomato, onion and cashews in a little water until soft, cool and blend to a smooth puree.',
    'Melt butter, add ginger garlic paste and fry for a minute.',
    'Add the puree, Kashmiri chilli powder, salt and sugar; simmer for ten minutes.',
    'Stir in cream, garam masala and crushed kasuri methi.',
    'Add paneer cubes and simmer for three minutes.']),
('palak_paneer', 'Palak Paneer', 'Paneer in a smooth, lightly spiced spinach gravy.', 'INDIAN', 'VEGETARIAN', '{LUNCH,DINNER}', 40, 'MEDIUM', 4, ARRAY[
    'Blanch the spinach for two minutes, cool in cold water and blend with green chilli.',
    'Heat oil, add cumin seeds, then onion, ginger and garlic, and fry until golden.',
    'Add tomato and cook until soft.',
    'Add the spinach puree, salt and garam masala and simmer for five minutes.',
    'Add paneer cubes and cream and cook for two more minutes.']),
('chole', 'Chole', 'Punjabi-style chickpeas simmered in a tangy, spiced onion and tomato gravy.', 'INDIAN', 'VEGAN', '{LUNCH,DINNER}', 50, 'MEDIUM', 4, ARRAY[
    'Soak the chickpeas overnight, then pressure-cook with salt until soft.',
    'Heat oil, add cumin seeds, then onion, and fry until deep golden.',
    'Add ginger garlic paste, tomato, turmeric and red chilli powder and cook until the oil separates.',
    'Add the chickpeas with some cooking water and the chole masala; simmer for fifteen minutes.',
    'Mash a few chickpeas to thicken and garnish with coriander leaves.']),
('rajma_chawal', 'Rajma Chawal', 'Comforting kidney bean curry served with steamed rice.', 'INDIAN', 'VEGAN', '{LUNCH,DINNER}', 60, 'MEDIUM', 4, ARRAY[
    'Soak the rajma overnight and pressure-cook with salt until very soft.',
    'Cook the rice separately and keep it warm.',
    'Heat oil, add cumin seeds and onion and fry until golden.',
    'Add ginger garlic paste, tomato, turmeric and red chilli powder and cook until thick.',
    'Add the rajma with its liquid and garam masala, simmer for twenty minutes and serve with rice.']),
('aloo_paratha', 'Aloo Paratha', 'Whole wheat flatbread stuffed with spiced mashed potato.', 'INDIAN', 'VEGETARIAN', '{BREAKFAST,LUNCH}', 40, 'MEDIUM', 4, ARRAY[
    'Knead the wheat flour with water and a pinch of salt into a soft dough and rest it.',
    'Boil, peel and mash the potatoes; mix with green chilli, coriander, amchur, cumin powder, chilli powder and salt.',
    'Roll a small disc of dough, place the filling in the centre, seal and roll out gently.',
    'Cook on a hot griddle with ghee until golden spots appear on both sides.',
    'Serve hot with curd.']),
('kanda_poha', 'Kanda Poha', 'Light flattened rice with onion, peanuts and curry leaves.', 'INDIAN', 'VEGAN', '{BREAKFAST,SNACK}', 20, 'EASY', 3, ARRAY[
    'Rinse the poha in a sieve and let it soften for five minutes.',
    'Heat oil, fry the peanuts until crisp and set aside.',
    'In the same oil add mustard seeds, curry leaves, green chilli, onion and diced potato; cook until the potato is tender.',
    'Add turmeric, salt, sugar and the poha; mix gently and steam covered for two minutes.',
    'Finish with lemon juice, peanuts and coriander leaves.']),
('rava_upma', 'Rava Upma', 'Savoury semolina porridge with vegetables and a South Indian tempering.', 'INDIAN', 'VEGAN', '{BREAKFAST}', 20, 'EASY', 3, ARRAY[
    'Dry roast the semolina until fragrant and set aside.',
    'Heat oil, add mustard seeds, urad dal, curry leaves, ginger and green chilli.',
    'Add onion, carrot and peas and cook for three minutes.',
    'Pour in water with salt and bring to a boil.',
    'Add the semolina slowly while stirring, cover and cook on low heat for two minutes.']),
('masala_dosa', 'Masala Dosa', 'Crisp fermented rice and lentil crepe filled with spiced potato.', 'INDIAN', 'VEGAN', '{BREAKFAST,LUNCH}', 60, 'HARD', 4, ARRAY[
    'Soak rice, urad dal and fenugreek seeds for six hours, grind to a smooth batter and ferment overnight.',
    'Boil and roughly mash the potatoes.',
    'Heat oil, add mustard seeds, curry leaves, green chilli and onion; add turmeric, salt and the potatoes.',
    'Spread a ladle of batter thinly on a hot griddle, drizzle oil and cook until crisp.',
    'Place the potato filling in the centre, fold and serve.']),
('idli_sambar', 'Idli Sambar', 'Steamed rice cakes with a tangy lentil and vegetable stew.', 'INDIAN', 'VEGAN', '{BREAKFAST}', 45, 'MEDIUM', 4, ARRAY[
    'Grind soaked rice and urad dal into a batter and ferment it overnight with salt.',
    'Steam the batter in greased idli moulds for twelve minutes.',
    'Pressure-cook the toor dal with turmeric until soft.',
    'Boil shallots, tomato and drumstick in tamarind water with sambar powder, then add the dal.',
    'Temper mustard seeds, curry leaves and asafoetida in oil and pour over the sambar.']),
('veg_pulao', 'Vegetable Pulao', 'One-pot basmati rice cooked with mixed vegetables and whole spices.', 'INDIAN', 'VEGAN', '{LUNCH,DINNER}', 35, 'EASY', 4, ARRAY[
    'Rinse and soak the rice for twenty minutes.',
    'Heat oil and fry cumin seeds, bay leaf, cinnamon, cloves and cardamom.',
    'Add onion and fry until light golden, then add carrot, beans and peas.',
    'Add the drained rice, water and salt and bring to a boil.',
    'Cover and cook on low heat until the rice is done; rest for five minutes.']),
('chicken_curry', 'Home-style Chicken Curry', 'Bone-in chicken simmered in a spiced onion, tomato and yogurt gravy.', 'INDIAN', 'NON_VEGETARIAN', '{LUNCH,DINNER}', 50, 'MEDIUM', 4, ARRAY[
    'Marinate the chicken with curd, turmeric, red chilli powder and salt for twenty minutes.',
    'Heat oil and fry the onion until deep brown.',
    'Add ginger garlic paste, tomato and coriander powder and cook until the oil separates.',
    'Add the chicken and cook on high heat for five minutes, then cover and simmer for twenty minutes.',
    'Sprinkle garam masala and coriander leaves.']),
('chicken_biryani', 'Chicken Biryani', 'Layered basmati rice and spiced chicken, slow-cooked with saffron and mint.', 'INDIAN', 'NON_VEGETARIAN', '{LUNCH,DINNER}', 90, 'HARD', 5, ARRAY[
    'Marinate the chicken with curd, ginger garlic paste, biryani masala, mint and salt for one hour.',
    'Fry the sliced onion in ghee until crisp and brown; keep half aside.',
    'Cook the marinated chicken with tomato and green chilli in the same pot until half done.',
    'Parboil the soaked rice in salted water until seventy percent cooked and drain.',
    'Layer the rice over the chicken, top with fried onion, coriander, mint and saffron milk.',
    'Seal the pot and cook on very low heat for twenty-five minutes.']),
('egg_curry', 'Egg Curry', 'Boiled eggs in a simple spiced onion and tomato gravy.', 'INDIAN', 'EGGETARIAN', '{LUNCH,DINNER}', 35, 'EASY', 3, ARRAY[
    'Hard-boil the eggs, peel them and make shallow slits.',
    'Heat oil and lightly fry the eggs with a pinch of turmeric; set aside.',
    'Fry the onion until golden, add ginger garlic paste and tomato and cook until soft.',
    'Add red chilli powder, coriander powder, salt and a cup of water; simmer for five minutes.',
    'Add the eggs and garam masala, simmer for three minutes and garnish with coriander leaves.']),
('masala_omelette', 'Masala Omelette', 'Quick omelette with onion, tomato and green chilli.', 'INDIAN', 'EGGETARIAN', '{BREAKFAST}', 10, 'EASY', 1, ARRAY[
    'Whisk the eggs with turmeric and salt.',
    'Stir in chopped onion, tomato, green chilli and coriander leaves.',
    'Heat oil in a pan, pour in the mixture and spread evenly.',
    'Cook until set, flip and cook the other side for a minute.',
    'Serve with toasted bread.']),
('aloo_gobi', 'Aloo Gobi', 'Dry stir-fry of cauliflower and potato with turmeric and cumin.', 'INDIAN', 'VEGAN', '{LUNCH,DINNER}', 35, 'EASY', 4, ARRAY[
    'Cut the cauliflower into florets and the potatoes into cubes.',
    'Heat oil, add cumin seeds, ginger and green chilli.',
    'Add onion and fry until soft, then add tomato, turmeric and coriander powder.',
    'Add the vegetables and salt, cover and cook on low heat until tender, stirring occasionally.',
    'Finish with garam masala.']),
('bhindi_masala', 'Bhindi Masala', 'Okra cooked until crisp-edged with onion and dry spices.', 'INDIAN', 'VEGAN', '{LUNCH,DINNER}', 30, 'EASY', 3, ARRAY[
    'Wash and dry the okra completely, then slice it.',
    'Heat oil, add cumin seeds and fry the okra on medium heat until it stops being sticky.',
    'Add onion and cook until soft, then add tomato.',
    'Add turmeric, red chilli powder, coriander powder, amchur and salt.',
    'Cook uncovered for five minutes and serve.']),
('baingan_bharta', 'Baingan Bharta', 'Smoky roasted brinjal mashed with onion, tomato and garlic.', 'INDIAN', 'VEGAN', '{LUNCH,DINNER}', 40, 'MEDIUM', 3, ARRAY[
    'Roast the brinjal directly over a flame until the skin chars and the inside is soft.',
    'Cool, peel and mash the flesh.',
    'Heat mustard oil, add garlic, ginger, green chilli and onion and fry until golden.',
    'Add tomato, red chilli powder and salt and cook until soft.',
    'Add the mashed brinjal, cook for five minutes and garnish with coriander leaves.']),
('pav_bhaji', 'Pav Bhaji', 'Mumbai street-style buttery mashed vegetable curry with soft bread rolls.', 'INDIAN', 'VEGETARIAN', '{DINNER,SNACK}', 45, 'MEDIUM', 4, ARRAY[
    'Boil the potatoes, cauliflower and peas until soft and mash them.',
    'Melt butter, fry onion and capsicum, then add tomato and cook until mushy.',
    'Add pav bhaji masala and salt, then the mashed vegetables and a little water.',
    'Simmer and mash for ten minutes until thick; finish with lemon juice and coriander leaves.',
    'Toast the pav in butter on a griddle and serve with the bhaji.']),
('moong_dal_khichdi', 'Moong Dal Khichdi', 'Soft one-pot rice and lentils, gentle and comforting.', 'INDIAN', 'VEGETARIAN', '{LUNCH,DINNER}', 30, 'EASY', 3, ARRAY[
    'Rinse the rice and moong dal together.',
    'Heat ghee in a pressure cooker, add cumin seeds, asafoetida and ginger.',
    'Add the rice and dal, turmeric, salt and water.',
    'Pressure-cook for four whistles and let the pressure release naturally.',
    'Stir well and add hot water if it is too thick.']),
('matar_paneer', 'Matar Paneer', 'Paneer and green peas in a homestyle tomato gravy.', 'INDIAN', 'VEGETARIAN', '{LUNCH,DINNER}', 40, 'MEDIUM', 4, ARRAY[
    'Blend onion and tomato separately into purees.',
    'Heat oil, fry the onion puree until golden, then add ginger garlic paste.',
    'Add the tomato puree, turmeric, red chilli powder and coriander powder and cook until thick.',
    'Add peas, salt and a cup of water and simmer until the peas are tender.',
    'Add paneer, cream and garam masala and simmer for three minutes.']),
('lemon_rice', 'Lemon Rice', 'Tangy South Indian rice with peanuts and curry leaves.', 'INDIAN', 'VEGAN', '{LUNCH}', 25, 'EASY', 3, ARRAY[
    'Cook the rice and spread it out to cool.',
    'Heat oil, fry the peanuts, then add mustard seeds, chana dal, urad dal, curry leaves and green chilli.',
    'Add turmeric and salt and turn off the heat.',
    'Mix the tempering into the rice with the lemon juice.']),
('curd_rice', 'Curd Rice', 'Cooling rice mixed with curd and a light mustard tempering.', 'INDIAN', 'VEGETARIAN', '{LUNCH}', 15, 'EASY', 2, ARRAY[
    'Cook the rice until very soft and mash it lightly.',
    'Cool, then mix in the curd, milk and salt.',
    'Heat oil, add mustard seeds, curry leaves, ginger and green chilli.',
    'Pour the tempering over the rice and mix.']),
('besan_chilla', 'Besan Chilla', 'Savoury gram flour pancakes with onion and tomato.', 'INDIAN', 'VEGAN', '{BREAKFAST}', 20, 'EASY', 2, ARRAY[
    'Whisk the gram flour with water, turmeric, carom seeds and salt into a smooth batter.',
    'Stir in onion, tomato, green chilli and coriander leaves.',
    'Spread a ladle of batter on a hot oiled pan.',
    'Cook until golden on both sides.']),
('suji_halwa', 'Suji Halwa', 'Quick semolina pudding with ghee, cardamom and nuts.', 'INDIAN', 'VEGETARIAN', '{SNACK}', 20, 'EASY', 4, ARRAY[
    'Boil the water with sugar and cardamom until the sugar dissolves.',
    'Roast the semolina in ghee on low heat until golden and fragrant.',
    'Carefully pour the hot syrup into the semolina while stirring.',
    'Cook until it leaves the sides of the pan and stir in cashews and raisins.']),
('rice_kheer', 'Rice Kheer', 'Slow-simmered rice and milk pudding with cardamom and saffron.', 'INDIAN', 'VEGETARIAN', '{SNACK}', 45, 'EASY', 4, ARRAY[
    'Rinse the rice and soak it for twenty minutes.',
    'Bring the milk to a boil, add the rice and simmer on low heat, stirring often.',
    'When the rice is soft and the milk has thickened, add sugar.',
    'Stir in cardamom, saffron, almonds and cashews and simmer for five minutes.',
    'Serve warm or chilled.']),
('masala_chai', 'Masala Chai', 'Milky spiced tea with ginger and cardamom.', 'INDIAN', 'VEGETARIAN', '{BREAKFAST,SNACK}', 10, 'EASY', 2, ARRAY[
    'Boil the water with crushed ginger and cardamom.',
    'Add the tea leaves and simmer for two minutes.',
    'Add milk and sugar and bring to a boil twice.',
    'Strain and serve hot.']),
('jeera_aloo', 'Jeera Aloo', 'Boiled potatoes tossed with cumin and dry spices.', 'INDIAN', 'VEGAN', '{LUNCH,DINNER,SNACK}', 25, 'EASY', 3, ARRAY[
    'Boil, peel and cube the potatoes.',
    'Heat oil, add cumin seeds and green chilli.',
    'Add turmeric, red chilli powder and the potatoes.',
    'Add amchur and salt and toss until lightly crisp.',
    'Garnish with coriander leaves.']),
('mutton_rogan_josh', 'Mutton Rogan Josh', 'Kashmiri-style slow-cooked mutton in a red, aromatic gravy.', 'INDIAN', 'NON_VEGETARIAN', '{DINNER}', 90, 'HARD', 4, ARRAY[
    'Heat mustard oil until it smokes lightly, then cool slightly and add bay leaf, cloves and cardamom.',
    'Add the mutton and sear on high heat until browned.',
    'Add onion, ginger and garlic and cook for five minutes.',
    'Mix Kashmiri chilli powder and fennel powder into the whisked curd and add to the pot.',
    'Cover and cook on low heat until the mutton is tender, about one hour.',
    'Finish with garam masala.']),
('fish_curry', 'Coconut Fish Curry', 'Coastal fish curry with coconut milk and tamarind.', 'INDIAN', 'NON_VEGETARIAN', '{LUNCH,DINNER}', 40, 'MEDIUM', 4, ARRAY[
    'Rub the fish with turmeric and salt and set aside.',
    'Heat coconut oil, add curry leaves and onion and fry until soft.',
    'Add ginger garlic paste, tomato, red chilli powder and coriander powder and cook until soft.',
    'Add tamarind water and simmer for five minutes.',
    'Add coconut milk and the fish and simmer gently for eight minutes without stirring.']),
('butter_chicken', 'Butter Chicken', 'Grilled chicken pieces in a creamy, buttery tomato gravy.', 'INDIAN', 'NON_VEGETARIAN', '{DINNER}', 60, 'MEDIUM', 4, ARRAY[
    'Marinate the chicken with curd, ginger garlic paste, chilli powder and salt for thirty minutes.',
    'Sear or grill the chicken until lightly charred.',
    'Cook tomato and cashews until soft and blend to a smooth puree.',
    'Melt butter, add the puree, Kashmiri chilli powder and honey and simmer for ten minutes.',
    'Add the chicken, cream, garam masala and kasuri methi and simmer for five minutes.']),
('dal_makhani', 'Dal Makhani', 'Creamy black lentils and kidney beans, slow-cooked with butter.', 'INDIAN', 'VEGETARIAN', '{DINNER}', 75, 'HARD', 4, ARRAY[
    'Soak the whole urad and rajma overnight and pressure-cook with salt until very soft.',
    'Melt butter, add ginger garlic paste and tomato and cook until thick.',
    'Add red chilli powder and the cooked lentils with their water.',
    'Simmer on low heat for thirty minutes, mashing lightly and stirring often.',
    'Stir in cream, garam masala and kasuri methi.']),
('sabudana_khichdi', 'Sabudana Khichdi', 'Soft tapioca pearls with peanuts and potato, popular for fasting days.', 'INDIAN', 'VEGETARIAN', '{BREAKFAST,SNACK}', 25, 'EASY', 2, ARRAY[
    'Soak the sabudana overnight in just enough water to cover it; drain well.',
    'Roast the peanuts and crush them coarsely.',
    'Heat ghee, add cumin seeds, green chilli and diced boiled potato.',
    'Add the sabudana, peanuts, salt and sugar and cook until the pearls turn translucent.',
    'Finish with lemon juice and coriander leaves.']),
('methi_thepla', 'Methi Thepla', 'Soft Gujarati flatbread with fenugreek leaves, good for travel.', 'INDIAN', 'VEGETARIAN', '{BREAKFAST,SNACK}', 35, 'MEDIUM', 4, ARRAY[
    'Mix wheat flour, gram flour, chopped fenugreek leaves, turmeric, chilli powder, carom seeds and salt.',
    'Add curd and a little oil and knead into a soft dough.',
    'Roll out thin rounds.',
    'Cook on a hot griddle with a little oil until golden on both sides.']),
('egg_bhurji', 'Egg Bhurji', 'Spiced Indian scrambled eggs served with pav.', 'INDIAN', 'EGGETARIAN', '{BREAKFAST,DINNER}', 15, 'EASY', 2, ARRAY[
    'Melt butter and fry onion and green chilli until soft.',
    'Add tomato, turmeric, red chilli powder and pav bhaji masala and cook for two minutes.',
    'Break in the eggs with salt and scramble on medium heat.',
    'Garnish with coriander leaves and serve with toasted pav.']),
('tomato_rasam', 'Tomato Rasam', 'Thin, peppery tomato and tamarind soup from South India.', 'INDIAN', 'VEGAN', '{LUNCH}', 25, 'EASY', 3, ARRAY[
    'Cook the toor dal until soft and mash it.',
    'Boil tomato and crushed garlic in tamarind water with rasam powder and salt.',
    'Add the dal and water and bring to a gentle froth; do not boil hard.',
    'Temper mustard seeds, cumin seeds, curry leaves and asafoetida in oil and pour over.',
    'Garnish with coriander leaves.']),
('veg_korma', 'Vegetable Korma', 'Mixed vegetables in a mild, creamy cashew and yogurt sauce.', 'INDIAN', 'VEGETARIAN', '{DINNER}', 45, 'MEDIUM', 4, ARRAY[
    'Soak the cashews in hot water and blend with the curd into a smooth paste.',
    'Heat oil, fry the onion until golden and add ginger garlic paste.',
    'Add the vegetables, coriander powder and salt and cook for five minutes.',
    'Add water, cover and cook until the vegetables are tender.',
    'Stir in the cashew paste and garam masala and simmer for five minutes.']),
('tandoori_chicken', 'Tandoori Chicken', 'Yogurt-marinated chicken roasted until smoky and charred.', 'INDIAN', 'NON_VEGETARIAN', '{DINNER,SNACK}', 60, 'MEDIUM', 4, ARRAY[
    'Make deep cuts in the chicken pieces and rub them with lemon juice and salt.',
    'Mix curd, tandoori masala, Kashmiri chilli powder, ginger garlic paste and mustard oil.',
    'Coat the chicken and marinate for at least two hours.',
    'Roast in a very hot oven or grill, turning once, until cooked through and charred.',
    'Serve with sliced onion and lemon wedges.']),
-- Indo-Chinese
('veg_hakka_noodles', 'Veg Hakka Noodles', 'Stir-fried noodles with crunchy vegetables and soy sauce.', 'INDO_CHINESE', 'VEGAN', '{DINNER}', 25, 'EASY', 3, ARRAY[
    'Boil the noodles until just cooked, drain and toss with a little oil.',
    'Heat oil on high heat and fry the garlic.',
    'Add cabbage, carrot and capsicum and stir-fry for two minutes.',
    'Add the noodles, soy sauce, vinegar, green chilli sauce, pepper and salt and toss well.',
    'Finish with spring onion.']),
('veg_fried_rice', 'Veg Fried Rice', 'Wok-tossed rice with vegetables and soy sauce.', 'INDO_CHINESE', 'VEGAN', '{LUNCH,DINNER}', 25, 'EASY', 3, ARRAY[
    'Cook the rice a few hours ahead and cool it completely.',
    'Heat oil on high heat and fry the garlic.',
    'Add carrot, beans and cabbage and stir-fry for two minutes.',
    'Add the rice, soy sauce, vinegar, pepper and salt and toss on high heat.',
    'Finish with spring onion.']),
('chilli_paneer', 'Chilli Paneer', 'Crisp paneer tossed with peppers in a spicy, tangy sauce.', 'INDO_CHINESE', 'VEGETARIAN', '{DINNER,SNACK}', 30, 'MEDIUM', 3, ARRAY[
    'Coat the paneer cubes in a batter of cornflour, flour, salt and water and shallow-fry until crisp.',
    'Heat a little oil and fry garlic, ginger and green chilli.',
    'Add onion and capsicum and stir-fry on high heat for two minutes.',
    'Add soy sauce, red chilli sauce, ketchup and vinegar.',
    'Toss in the paneer and finish with spring onion.']),
('gobi_manchurian', 'Gobi Manchurian', 'Fried cauliflower florets in a garlicky Manchurian sauce.', 'INDO_CHINESE', 'VEGAN', '{DINNER,SNACK}', 40, 'MEDIUM', 3, ARRAY[
    'Blanch the cauliflower florets for two minutes and drain.',
    'Coat them in a batter of cornflour, flour, salt and water and deep-fry until crisp.',
    'Heat a little oil and fry garlic, ginger and green chilli.',
    'Add soy sauce, ketchup, red chilli sauce, vinegar and a splash of water.',
    'Toss in the fried florets and spring onion and serve immediately.']),
('chicken_fried_rice', 'Chicken Fried Rice', 'Fried rice with chicken, egg and spring onion.', 'INDO_CHINESE', 'NON_VEGETARIAN', '{LUNCH,DINNER}', 30, 'EASY', 3, ARRAY[
    'Cook the rice ahead and cool it completely.',
    'Stir-fry thin chicken strips in hot oil until cooked and set aside.',
    'Scramble the eggs in the same pan and set aside.',
    'Fry garlic and carrot, then add the rice, soy sauce, pepper and salt.',
    'Return the chicken and egg, toss well and finish with spring onion.']),
('schezwan_noodles', 'Schezwan Noodles', 'Fiery noodles tossed in Schezwan sauce with vegetables.', 'INDO_CHINESE', 'VEGAN', '{DINNER}', 25, 'EASY', 3, ARRAY[
    'Boil the noodles until just cooked and drain.',
    'Heat oil and fry the garlic.',
    'Add cabbage, capsicum and carrot and stir-fry for two minutes.',
    'Add Schezwan sauce, soy sauce, vinegar and salt.',
    'Toss in the noodles and spring onion.']),
('hot_and_sour_soup', 'Hot and Sour Soup', 'Thick, peppery soup with vegetables, soy and vinegar.', 'INDO_CHINESE', 'VEGAN', '{DINNER,SNACK}', 25, 'EASY', 3, ARRAY[
    'Heat oil and fry garlic and ginger.',
    'Add finely chopped cabbage, carrot, beans and mushroom and stir-fry for a minute.',
    'Add water, soy sauce, red chilli sauce, pepper and salt and bring to a boil.',
    'Thicken with cornflour mixed in cold water.',
    'Stir in the vinegar and spring onion just before serving.']),
-- Italian
('penne_arrabbiata', 'Penne Arrabbiata', 'Penne in a spicy garlic and tomato sauce.', 'ITALIAN', 'VEGAN', '{LUNCH,DINNER}', 25, 'EASY', 2, ARRAY[
    'Cook the penne in well-salted boiling water until al dente.',
    'Warm the olive oil with sliced garlic and chilli flakes without browning the garlic.',
    'Add the pasta sauce and simmer for five minutes.',
    'Toss in the penne with a splash of pasta water and finish with torn basil.']),
('white_sauce_pasta', 'White Sauce Pasta', 'Macaroni in a creamy bechamel sauce with corn and peppers.', 'ITALIAN', 'VEGETARIAN', '{LUNCH,DINNER}', 30, 'EASY', 2, ARRAY[
    'Boil the macaroni until al dente and drain.',
    'Melt butter, stir in the flour and cook for a minute.',
    'Whisk in the milk gradually and cook until smooth and thick.',
    'Add cheese, corn, capsicum, mixed herbs, pepper and salt.',
    'Fold in the pasta and serve hot.']),
('margherita_pizza', 'Margherita Pizza', 'Classic pizza with tomato sauce, mozzarella and basil.', 'ITALIAN', 'VEGETARIAN', '{DINNER}', 30, 'MEDIUM', 2, ARRAY[
    'Preheat the oven to its highest setting.',
    'Spread pizza sauce over the base.',
    'Top with sliced tomato and torn mozzarella.',
    'Bake for ten to twelve minutes until the cheese bubbles.',
    'Finish with basil leaves, oregano and a drizzle of olive oil.']),
('mushroom_risotto', 'Mushroom Risotto', 'Creamy arborio rice with sauteed mushrooms and parmesan.', 'ITALIAN', 'VEGETARIAN', '{DINNER}', 45, 'MEDIUM', 3, ARRAY[
    'Saute the mushrooms in olive oil until golden and set aside.',
    'Soften the onion and garlic in butter, add the rice and stir for two minutes.',
    'Add hot water one ladle at a time, stirring until each addition is absorbed.',
    'After about twenty minutes, when the rice is creamy and just tender, fold in the mushrooms.',
    'Stir in parmesan, pepper and salt and rest for two minutes.']),
('spaghetti_aglio_olio', 'Spaghetti Aglio e Olio', 'Spaghetti tossed with garlic, olive oil and chilli.', 'ITALIAN', 'VEGAN', '{DINNER}', 20, 'EASY', 2, ARRAY[
    'Cook the spaghetti in well-salted boiling water until al dente.',
    'Gently cook sliced garlic in olive oil until pale golden.',
    'Add chilli flakes and a ladle of pasta water.',
    'Toss in the spaghetti until glossy and finish with parsley.']),
('pesto_pasta', 'Pesto Pasta', 'Fusilli tossed with basil pesto and cherry tomatoes.', 'ITALIAN', 'VEGETARIAN', '{LUNCH,DINNER}', 20, 'EASY', 2, ARRAY[
    'Cook the fusilli until al dente and keep some pasta water.',
    'Warm the halved cherry tomatoes in olive oil for two minutes.',
    'Off the heat, toss the pasta with pesto and a splash of pasta water.',
    'Add the tomatoes and top with parmesan.']),
('vegetable_lasagne', 'Vegetable Lasagne', 'Layers of pasta, vegetables, tomato sauce, bechamel and cheese.', 'ITALIAN', 'VEGETARIAN', '{DINNER}', 75, 'HARD', 4, ARRAY[
    'Saute the zucchini, mushroom and spinach and mix with the pasta sauce and oregano.',
    'Make a bechamel with butter, flour and milk, seasoned with salt.',
    'Layer lasagne sheets, vegetable sauce, bechamel and mozzarella; repeat three times.',
    'Top with mozzarella and parmesan.',
    'Bake covered for twenty-five minutes, then uncovered until golden; rest ten minutes.']),
-- Mexican
('veg_tacos', 'Bean Tacos', 'Crunchy taco shells with refried beans, salad and cheese.', 'MEXICAN', 'VEGETARIAN', '{DINNER,SNACK}', 30, 'EASY', 3, ARRAY[
    'Fry the onion in oil, add the refried beans and taco seasoning and heat through.',
    'Warm the taco shells in the oven for five minutes.',
    'Fill each shell with beans.',
    'Top with lettuce, tomato, grated cheese and sour cream.']),
('burrito_bowl', 'Burrito Bowl', 'Rice bowl with beans, corn, salsa and avocado.', 'MEXICAN', 'VEGETARIAN', '{LUNCH,DINNER}', 40, 'MEDIUM', 2, ARRAY[
    'Soak the black beans overnight and cook until soft, then season with cumin and salt.',
    'Cook the rice and stir in lemon juice and coriander leaves.',
    'Char the corn in a dry pan.',
    'Chop tomato and onion and slice the avocado.',
    'Assemble the bowls with rice, beans, corn, vegetables, salsa and sour cream.']),
('chicken_quesadilla', 'Chicken Quesadilla', 'Toasted tortillas filled with spiced chicken and melted cheese.', 'MEXICAN', 'NON_VEGETARIAN', '{LUNCH,DINNER,SNACK}', 25, 'EASY', 2, ARRAY[
    'Cook thin chicken strips with taco seasoning, onion and capsicum until done.',
    'Spread the filling and cheese over half of each tortilla and fold.',
    'Toast in a buttered pan until golden and the cheese melts.',
    'Cut into wedges and serve with salsa.']),
('guacamole_nachos', 'Guacamole with Nachos', 'Fresh avocado dip served with tortilla chips.', 'MEXICAN', 'VEGAN', '{SNACK}', 15, 'EASY', 2, ARRAY[
    'Mash the avocados with lemon juice and salt.',
    'Fold in finely chopped onion, tomato, jalapeno and coriander leaves.',
    'Serve immediately with nachos.']),
('mexican_rice', 'Mexican Rice', 'Tomato rice with peppers, corn and smoky spices.', 'MEXICAN', 'VEGAN', '{LUNCH,DINNER}', 35, 'EASY', 3, ARRAY[
    'Rinse the rice and fry it in oil until lightly toasted.',
    'Add onion, garlic and capsicum and cook for two minutes.',
    'Add tomato puree, cumin powder, paprika, salt and water.',
    'Add the corn, cover and simmer until the rice is cooked.',
    'Rest for five minutes and fluff.']),
-- Continental
('veg_cheese_sandwich', 'Vegetable Cheese Sandwich', 'Layered sandwich with cucumber, tomato, potato and cheese.', 'CONTINENTAL', 'VEGETARIAN', '{BREAKFAST,SNACK}', 15, 'EASY', 2, ARRAY[
    'Butter the bread slices.',
    'Layer sliced boiled potato, cucumber, tomato and onion.',
    'Season with pepper and salt and add grated cheese.',
    'Close the sandwiches and toast or grill until golden.']),
('french_toast', 'French Toast', 'Bread soaked in sweet egg custard and pan-fried in butter.', 'CONTINENTAL', 'EGGETARIAN', '{BREAKFAST}', 15, 'EASY', 2, ARRAY[
    'Whisk the eggs with milk, sugar and cinnamon.',
    'Dip each bread slice in the mixture.',
    'Cook in butter on medium heat until golden on both sides.',
    'Drizzle with honey and serve.']),
('pancakes', 'Fluffy Pancakes', 'Soft breakfast pancakes served with honey.', 'CONTINENTAL', 'EGGETARIAN', '{BREAKFAST,SNACK}', 25, 'EASY', 3, ARRAY[
    'Mix flour, sugar, baking powder and salt.',
    'Whisk in milk, egg and melted butter until just combined.',
    'Pour small ladles onto a hot buttered pan.',
    'Flip when bubbles appear and cook until golden.',
    'Serve with honey.']),
('tomato_soup', 'Cream of Tomato Soup', 'Smooth tomato soup finished with butter and cream.', 'CONTINENTAL', 'VEGETARIAN', '{LUNCH,DINNER}', 30, 'EASY', 3, ARRAY[
    'Melt butter and soften the onion and garlic.',
    'Add chopped tomato and water and simmer for fifteen minutes.',
    'Blend until smooth and strain.',
    'Season with sugar, pepper and salt and simmer for two minutes.',
    'Finish with cream and basil.']),
('grilled_chicken_salad', 'Grilled Chicken Salad', 'Herby grilled chicken over crisp greens with a honey lemon dressing.', 'CONTINENTAL', 'NON_VEGETARIAN', '{LUNCH,DINNER}', 30, 'EASY', 2, ARRAY[
    'Season the chicken breast with mixed herbs, pepper, salt and a little olive oil.',
    'Grill for six minutes per side until cooked through and rest it.',
    'Whisk olive oil, lemon juice, honey, pepper and salt into a dressing.',
    'Toss lettuce, cucumber and cherry tomatoes with the dressing.',
    'Slice the chicken and place on top.']),
('overnight_oats', 'Overnight Oats', 'No-cook oats soaked overnight with milk, curd and banana.', 'CONTINENTAL', 'VEGETARIAN', '{BREAKFAST}', 10, 'EASY', 1, ARRAY[
    'Mix the oats with milk, curd and honey in a jar.',
    'Cover and refrigerate overnight.',
    'Top with sliced banana and chopped almonds in the morning.']);

INSERT INTO seed_recipe_ingredients (recipe_key, ingredient_key, quantity, unit, is_essential) VALUES
('dal_tadka', 'toor_dal', 200, 'G', true), ('dal_tadka', 'onion', 100, 'G', false), ('dal_tadka', 'tomato', 150, 'G', false),
('dal_tadka', 'garlic', 15, 'G', false), ('dal_tadka', 'ginger', 10, 'G', false), ('dal_tadka', 'green_chilli', 10, 'G', false),
('dal_tadka', 'cumin_seeds', 5, 'G', false), ('dal_tadka', 'turmeric', 3, 'G', false), ('dal_tadka', 'red_chilli_powder', 3, 'G', false),
('dal_tadka', 'ghee', 20, 'G', false), ('dal_tadka', 'salt', 8, 'G', false), ('dal_tadka', 'coriander_leaves', 10, 'G', false),

('jeera_rice', 'basmati_rice', 250, 'G', true), ('jeera_rice', 'cumin_seeds', 5, 'G', true), ('jeera_rice', 'cooking_oil', 15, 'ML', false),
('jeera_rice', 'bay_leaf', 1, 'G', false), ('jeera_rice', 'salt', 5, 'G', false), ('jeera_rice', 'water', 500, 'ML', false),

('paneer_butter_masala', 'paneer', 250, 'G', true), ('paneer_butter_masala', 'tomato', 300, 'G', true), ('paneer_butter_masala', 'onion', 100, 'G', false),
('paneer_butter_masala', 'butter', 40, 'G', false), ('paneer_butter_masala', 'fresh_cream', 100, 'ML', false), ('paneer_butter_masala', 'cashews', 30, 'G', false),
('paneer_butter_masala', 'ginger_garlic_paste', 15, 'G', false), ('paneer_butter_masala', 'kashmiri_chilli_powder', 5, 'G', false),
('paneer_butter_masala', 'garam_masala', 3, 'G', false), ('paneer_butter_masala', 'kasuri_methi', 2, 'G', false),
('paneer_butter_masala', 'sugar', 5, 'G', false), ('paneer_butter_masala', 'salt', 6, 'G', false),

('palak_paneer', 'spinach', 500, 'G', true), ('palak_paneer', 'paneer', 200, 'G', true), ('palak_paneer', 'onion', 100, 'G', false),
('palak_paneer', 'tomato', 100, 'G', false), ('palak_paneer', 'garlic', 10, 'G', false), ('palak_paneer', 'ginger', 10, 'G', false),
('palak_paneer', 'green_chilli', 10, 'G', false), ('palak_paneer', 'cumin_seeds', 3, 'G', false), ('palak_paneer', 'garam_masala', 2, 'G', false),
('palak_paneer', 'fresh_cream', 50, 'ML', false), ('palak_paneer', 'cooking_oil', 30, 'ML', false), ('palak_paneer', 'salt', 6, 'G', false),

('chole', 'chickpeas', 250, 'G', true), ('chole', 'chole_masala', 10, 'G', true), ('chole', 'onion', 150, 'G', false),
('chole', 'tomato', 200, 'G', false), ('chole', 'ginger_garlic_paste', 15, 'G', false), ('chole', 'cooking_oil', 30, 'ML', false),
('chole', 'cumin_seeds', 3, 'G', false), ('chole', 'turmeric', 2, 'G', false), ('chole', 'red_chilli_powder', 3, 'G', false),
('chole', 'salt', 6, 'G', false), ('chole', 'coriander_leaves', 10, 'G', false),

('rajma_chawal', 'rajma', 250, 'G', true), ('rajma_chawal', 'rice', 300, 'G', true), ('rajma_chawal', 'onion', 150, 'G', false),
('rajma_chawal', 'tomato', 200, 'G', false), ('rajma_chawal', 'ginger_garlic_paste', 15, 'G', false), ('rajma_chawal', 'cumin_seeds', 3, 'G', false),
('rajma_chawal', 'garam_masala', 3, 'G', false), ('rajma_chawal', 'red_chilli_powder', 3, 'G', false), ('rajma_chawal', 'turmeric', 2, 'G', false),
('rajma_chawal', 'cooking_oil', 30, 'ML', false), ('rajma_chawal', 'salt', 8, 'G', false),

('aloo_paratha', 'wheat_flour', 300, 'G', true), ('aloo_paratha', 'potato', 400, 'G', true), ('aloo_paratha', 'green_chilli', 10, 'G', false),
('aloo_paratha', 'coriander_leaves', 10, 'G', false), ('aloo_paratha', 'amchur', 3, 'G', false), ('aloo_paratha', 'cumin_powder', 3, 'G', false),
('aloo_paratha', 'red_chilli_powder', 2, 'G', false), ('aloo_paratha', 'salt', 6, 'G', false), ('aloo_paratha', 'ghee', 40, 'G', false),
('aloo_paratha', 'curd', 200, 'G', false),

('kanda_poha', 'poha', 200, 'G', true), ('kanda_poha', 'onion', 100, 'G', false), ('kanda_poha', 'potato', 100, 'G', false),
('kanda_poha', 'peanuts', 30, 'G', false), ('kanda_poha', 'green_chilli', 10, 'G', false), ('kanda_poha', 'mustard_seeds', 3, 'G', false),
('kanda_poha', 'curry_leaves', 5, 'G', false), ('kanda_poha', 'turmeric', 2, 'G', false), ('kanda_poha', 'lemon', 1, 'PCS', false),
('kanda_poha', 'sugar', 5, 'G', false), ('kanda_poha', 'salt', 4, 'G', false), ('kanda_poha', 'cooking_oil', 20, 'ML', false),
('kanda_poha', 'coriander_leaves', 10, 'G', false),

('rava_upma', 'semolina', 180, 'G', true), ('rava_upma', 'onion', 80, 'G', false), ('rava_upma', 'green_chilli', 10, 'G', false),
('rava_upma', 'ginger', 5, 'G', false), ('rava_upma', 'mustard_seeds', 3, 'G', false), ('rava_upma', 'urad_dal', 5, 'G', false),
('rava_upma', 'curry_leaves', 5, 'G', false), ('rava_upma', 'cooking_oil', 20, 'ML', false), ('rava_upma', 'salt', 5, 'G', false),
('rava_upma', 'water', 500, 'ML', false), ('rava_upma', 'carrot', 50, 'G', false), ('rava_upma', 'green_peas', 50, 'G', false),

('masala_dosa', 'idli_rice', 300, 'G', true), ('masala_dosa', 'urad_dal', 100, 'G', true), ('masala_dosa', 'potato', 400, 'G', true),
('masala_dosa', 'fenugreek_seeds', 3, 'G', false), ('masala_dosa', 'onion', 100, 'G', false), ('masala_dosa', 'mustard_seeds', 3, 'G', false),
('masala_dosa', 'curry_leaves', 5, 'G', false), ('masala_dosa', 'turmeric', 2, 'G', false), ('masala_dosa', 'green_chilli', 10, 'G', false),
('masala_dosa', 'cooking_oil', 40, 'ML', false), ('masala_dosa', 'salt', 8, 'G', false),

('idli_sambar', 'idli_rice', 300, 'G', true), ('idli_sambar', 'urad_dal', 100, 'G', true), ('idli_sambar', 'toor_dal', 100, 'G', true),
('idli_sambar', 'sambar_powder', 15, 'G', false), ('idli_sambar', 'tamarind', 15, 'G', false), ('idli_sambar', 'drumstick', 1, 'PCS', false),
('idli_sambar', 'shallots', 100, 'G', false), ('idli_sambar', 'tomato', 100, 'G', false), ('idli_sambar', 'mustard_seeds', 3, 'G', false),
('idli_sambar', 'curry_leaves', 5, 'G', false), ('idli_sambar', 'asafoetida', 1, 'G', false), ('idli_sambar', 'turmeric', 2, 'G', false),
('idli_sambar', 'cooking_oil', 20, 'ML', false), ('idli_sambar', 'salt', 8, 'G', false),

('veg_pulao', 'basmati_rice', 300, 'G', true), ('veg_pulao', 'carrot', 80, 'G', false), ('veg_pulao', 'french_beans', 80, 'G', false),
('veg_pulao', 'green_peas', 80, 'G', false), ('veg_pulao', 'onion', 100, 'G', false), ('veg_pulao', 'bay_leaf', 1, 'G', false),
('veg_pulao', 'cinnamon', 2, 'G', false), ('veg_pulao', 'cloves', 1, 'G', false), ('veg_pulao', 'green_cardamom', 1, 'G', false),
('veg_pulao', 'cumin_seeds', 3, 'G', false), ('veg_pulao', 'cooking_oil', 30, 'ML', false), ('veg_pulao', 'salt', 6, 'G', false),
('veg_pulao', 'water', 600, 'ML', false),

('chicken_curry', 'chicken', 750, 'G', true), ('chicken_curry', 'onion', 250, 'G', false), ('chicken_curry', 'tomato', 200, 'G', false),
('chicken_curry', 'ginger_garlic_paste', 25, 'G', false), ('chicken_curry', 'curd', 100, 'G', false), ('chicken_curry', 'coriander_powder', 8, 'G', false),
('chicken_curry', 'red_chilli_powder', 5, 'G', false), ('chicken_curry', 'turmeric', 3, 'G', false), ('chicken_curry', 'garam_masala', 4, 'G', false),
('chicken_curry', 'cooking_oil', 40, 'ML', false), ('chicken_curry', 'salt', 8, 'G', false), ('chicken_curry', 'coriander_leaves', 10, 'G', false),

('chicken_biryani', 'basmati_rice', 500, 'G', true), ('chicken_biryani', 'chicken', 750, 'G', true), ('chicken_biryani', 'onion', 300, 'G', false),
('chicken_biryani', 'curd', 200, 'G', false), ('chicken_biryani', 'tomato', 100, 'G', false), ('chicken_biryani', 'ginger_garlic_paste', 30, 'G', false),
('chicken_biryani', 'biryani_masala', 15, 'G', false), ('chicken_biryani', 'mint_leaves', 20, 'G', false), ('chicken_biryani', 'coriander_leaves', 20, 'G', false),
('chicken_biryani', 'ghee', 50, 'G', false), ('chicken_biryani', 'saffron', 0.2, 'G', false), ('chicken_biryani', 'milk', 50, 'ML', false),
('chicken_biryani', 'salt', 12, 'G', false), ('chicken_biryani', 'green_chilli', 10, 'G', false),

('egg_curry', 'eggs', 6, 'PCS', true), ('egg_curry', 'onion', 150, 'G', false), ('egg_curry', 'tomato', 150, 'G', false),
('egg_curry', 'ginger_garlic_paste', 15, 'G', false), ('egg_curry', 'turmeric', 2, 'G', false), ('egg_curry', 'red_chilli_powder', 4, 'G', false),
('egg_curry', 'coriander_powder', 5, 'G', false), ('egg_curry', 'garam_masala', 3, 'G', false), ('egg_curry', 'cooking_oil', 30, 'ML', false),
('egg_curry', 'salt', 5, 'G', false), ('egg_curry', 'coriander_leaves', 10, 'G', false),

('masala_omelette', 'eggs', 2, 'PCS', true), ('masala_omelette', 'onion', 30, 'G', false), ('masala_omelette', 'tomato', 30, 'G', false),
('masala_omelette', 'green_chilli', 5, 'G', false), ('masala_omelette', 'coriander_leaves', 5, 'G', false), ('masala_omelette', 'turmeric', 0.5, 'G', false),
('masala_omelette', 'salt', 1, 'G', false), ('masala_omelette', 'cooking_oil', 10, 'ML', false), ('masala_omelette', 'white_bread', 2, 'PCS', false),

('aloo_gobi', 'cauliflower', 500, 'G', true), ('aloo_gobi', 'potato', 300, 'G', true), ('aloo_gobi', 'onion', 100, 'G', false),
('aloo_gobi', 'tomato', 100, 'G', false), ('aloo_gobi', 'ginger', 10, 'G', false), ('aloo_gobi', 'green_chilli', 10, 'G', false),
('aloo_gobi', 'cumin_seeds', 3, 'G', false), ('aloo_gobi', 'turmeric', 3, 'G', false), ('aloo_gobi', 'coriander_powder', 5, 'G', false),
('aloo_gobi', 'garam_masala', 2, 'G', false), ('aloo_gobi', 'cooking_oil', 30, 'ML', false), ('aloo_gobi', 'salt', 6, 'G', false),

('bhindi_masala', 'okra', 400, 'G', true), ('bhindi_masala', 'onion', 150, 'G', false), ('bhindi_masala', 'tomato', 100, 'G', false),
('bhindi_masala', 'amchur', 3, 'G', false), ('bhindi_masala', 'coriander_powder', 5, 'G', false), ('bhindi_masala', 'red_chilli_powder', 3, 'G', false),
('bhindi_masala', 'turmeric', 2, 'G', false), ('bhindi_masala', 'cumin_seeds', 3, 'G', false), ('bhindi_masala', 'cooking_oil', 30, 'ML', false),
('bhindi_masala', 'salt', 5, 'G', false),

('baingan_bharta', 'brinjal', 500, 'G', true), ('baingan_bharta', 'onion', 150, 'G', false), ('baingan_bharta', 'tomato', 150, 'G', false),
('baingan_bharta', 'garlic', 15, 'G', false), ('baingan_bharta', 'green_chilli', 10, 'G', false), ('baingan_bharta', 'ginger', 5, 'G', false),
('baingan_bharta', 'red_chilli_powder', 3, 'G', false), ('baingan_bharta', 'mustard_oil', 30, 'ML', false), ('baingan_bharta', 'salt', 5, 'G', false),
('baingan_bharta', 'coriander_leaves', 10, 'G', false),

('pav_bhaji', 'pav', 8, 'PCS', true), ('pav_bhaji', 'potato', 400, 'G', true), ('pav_bhaji', 'pav_bhaji_masala', 15, 'G', true),
('pav_bhaji', 'cauliflower', 150, 'G', false), ('pav_bhaji', 'green_peas', 100, 'G', false), ('pav_bhaji', 'capsicum', 100, 'G', false),
('pav_bhaji', 'onion', 150, 'G', false), ('pav_bhaji', 'tomato', 300, 'G', false), ('pav_bhaji', 'butter', 80, 'G', false),
('pav_bhaji', 'lemon', 1, 'PCS', false), ('pav_bhaji', 'salt', 6, 'G', false), ('pav_bhaji', 'coriander_leaves', 10, 'G', false),

('moong_dal_khichdi', 'rice', 150, 'G', true), ('moong_dal_khichdi', 'moong_dal', 100, 'G', true), ('moong_dal_khichdi', 'turmeric', 2, 'G', false),
('moong_dal_khichdi', 'cumin_seeds', 3, 'G', false), ('moong_dal_khichdi', 'asafoetida', 0.5, 'G', false), ('moong_dal_khichdi', 'ghee', 20, 'G', false),
('moong_dal_khichdi', 'salt', 6, 'G', false), ('moong_dal_khichdi', 'water', 800, 'ML', false), ('moong_dal_khichdi', 'ginger', 5, 'G', false),

('matar_paneer', 'paneer', 200, 'G', true), ('matar_paneer', 'green_peas', 200, 'G', true), ('matar_paneer', 'onion', 150, 'G', false),
('matar_paneer', 'tomato', 200, 'G', false), ('matar_paneer', 'ginger_garlic_paste', 15, 'G', false), ('matar_paneer', 'red_chilli_powder', 4, 'G', false),
('matar_paneer', 'turmeric', 2, 'G', false), ('matar_paneer', 'coriander_powder', 5, 'G', false), ('matar_paneer', 'garam_masala', 3, 'G', false),
('matar_paneer', 'cooking_oil', 30, 'ML', false), ('matar_paneer', 'salt', 6, 'G', false), ('matar_paneer', 'fresh_cream', 30, 'ML', false),

('lemon_rice', 'rice', 250, 'G', true), ('lemon_rice', 'lemon', 2, 'PCS', true), ('lemon_rice', 'peanuts', 30, 'G', false),
('lemon_rice', 'mustard_seeds', 3, 'G', false), ('lemon_rice', 'chana_dal', 10, 'G', false), ('lemon_rice', 'urad_dal', 10, 'G', false),
('lemon_rice', 'curry_leaves', 5, 'G', false), ('lemon_rice', 'green_chilli', 10, 'G', false), ('lemon_rice', 'turmeric', 2, 'G', false),
('lemon_rice', 'cooking_oil', 20, 'ML', false), ('lemon_rice', 'salt', 5, 'G', false),

('curd_rice', 'rice', 150, 'G', true), ('curd_rice', 'curd', 250, 'G', true), ('curd_rice', 'milk', 50, 'ML', false),
('curd_rice', 'mustard_seeds', 2, 'G', false), ('curd_rice', 'curry_leaves', 3, 'G', false), ('curd_rice', 'green_chilli', 5, 'G', false),
('curd_rice', 'ginger', 5, 'G', false), ('curd_rice', 'cooking_oil', 10, 'ML', false), ('curd_rice', 'salt', 3, 'G', false),

('besan_chilla', 'gram_flour', 150, 'G', true), ('besan_chilla', 'onion', 60, 'G', false), ('besan_chilla', 'tomato', 60, 'G', false),
('besan_chilla', 'green_chilli', 5, 'G', false), ('besan_chilla', 'coriander_leaves', 10, 'G', false), ('besan_chilla', 'carom_seeds', 1, 'G', false),
('besan_chilla', 'turmeric', 1, 'G', false), ('besan_chilla', 'cooking_oil', 15, 'ML', false), ('besan_chilla', 'salt', 3, 'G', false),
('besan_chilla', 'water', 200, 'ML', false),

('suji_halwa', 'semolina', 150, 'G', true), ('suji_halwa', 'ghee', 100, 'G', true), ('suji_halwa', 'sugar', 150, 'G', true),
('suji_halwa', 'water', 400, 'ML', false), ('suji_halwa', 'green_cardamom', 1, 'G', false), ('suji_halwa', 'cashews', 20, 'G', false),
('suji_halwa', 'raisins', 15, 'G', false),

('rice_kheer', 'milk', 1000, 'ML', true), ('rice_kheer', 'rice', 60, 'G', true), ('rice_kheer', 'sugar', 100, 'G', true),
('rice_kheer', 'green_cardamom', 1, 'G', false), ('rice_kheer', 'almonds', 15, 'G', false), ('rice_kheer', 'cashews', 15, 'G', false),
('rice_kheer', 'saffron', 0.1, 'G', false),

('masala_chai', 'tea_leaves', 6, 'G', true), ('masala_chai', 'milk', 200, 'ML', true), ('masala_chai', 'water', 200, 'ML', false),
('masala_chai', 'sugar', 15, 'G', false), ('masala_chai', 'ginger', 5, 'G', false), ('masala_chai', 'green_cardamom', 1, 'G', false),

('jeera_aloo', 'potato', 500, 'G', true), ('jeera_aloo', 'cumin_seeds', 5, 'G', true), ('jeera_aloo', 'green_chilli', 5, 'G', false),
('jeera_aloo', 'turmeric', 2, 'G', false), ('jeera_aloo', 'red_chilli_powder', 2, 'G', false), ('jeera_aloo', 'amchur', 2, 'G', false),
('jeera_aloo', 'cooking_oil', 25, 'ML', false), ('jeera_aloo', 'salt', 5, 'G', false), ('jeera_aloo', 'coriander_leaves', 5, 'G', false),

('mutton_rogan_josh', 'mutton', 750, 'G', true), ('mutton_rogan_josh', 'curd', 200, 'G', false), ('mutton_rogan_josh', 'onion', 150, 'G', false),
('mutton_rogan_josh', 'kashmiri_chilli_powder', 10, 'G', false), ('mutton_rogan_josh', 'fennel_seeds', 5, 'G', false), ('mutton_rogan_josh', 'ginger', 15, 'G', false),
('mutton_rogan_josh', 'garlic', 15, 'G', false), ('mutton_rogan_josh', 'garam_masala', 4, 'G', false), ('mutton_rogan_josh', 'bay_leaf', 1, 'G', false),
('mutton_rogan_josh', 'cloves', 1, 'G', false), ('mutton_rogan_josh', 'green_cardamom', 2, 'G', false), ('mutton_rogan_josh', 'mustard_oil', 50, 'ML', false),
('mutton_rogan_josh', 'salt', 8, 'G', false),

('fish_curry', 'fish', 500, 'G', true), ('fish_curry', 'coconut_milk', 200, 'ML', true), ('fish_curry', 'onion', 150, 'G', false),
('fish_curry', 'tomato', 100, 'G', false), ('fish_curry', 'tamarind', 15, 'G', false), ('fish_curry', 'ginger_garlic_paste', 15, 'G', false),
('fish_curry', 'turmeric', 3, 'G', false), ('fish_curry', 'red_chilli_powder', 5, 'G', false), ('fish_curry', 'coriander_powder', 5, 'G', false),
('fish_curry', 'curry_leaves', 5, 'G', false), ('fish_curry', 'coconut_oil', 30, 'ML', false), ('fish_curry', 'salt', 6, 'G', false),

('butter_chicken', 'chicken_breast', 500, 'G', true), ('butter_chicken', 'tomato', 400, 'G', true), ('butter_chicken', 'curd', 100, 'G', false),
('butter_chicken', 'butter', 50, 'G', false), ('butter_chicken', 'fresh_cream', 100, 'ML', false), ('butter_chicken', 'ginger_garlic_paste', 20, 'G', false),
('butter_chicken', 'kashmiri_chilli_powder', 8, 'G', false), ('butter_chicken', 'garam_masala', 4, 'G', false), ('butter_chicken', 'kasuri_methi', 2, 'G', false),
('butter_chicken', 'honey', 10, 'G', false), ('butter_chicken', 'salt', 8, 'G', false), ('butter_chicken', 'cashews', 30, 'G', false),

('dal_makhani', 'whole_urad', 200, 'G', true), ('dal_makhani', 'rajma', 50, 'G', false), ('dal_makhani', 'butter', 50, 'G', false),
('dal_makhani', 'fresh_cream', 100, 'ML', false), ('dal_makhani', 'tomato', 200, 'G', false), ('dal_makhani', 'ginger_garlic_paste', 15, 'G', false),
('dal_makhani', 'red_chilli_powder', 4, 'G', false), ('dal_makhani', 'garam_masala', 3, 'G', false), ('dal_makhani', 'kasuri_methi', 2, 'G', false),
('dal_makhani', 'salt', 8, 'G', false),

('sabudana_khichdi', 'sabudana', 200, 'G', true), ('sabudana_khichdi', 'peanuts', 60, 'G', true), ('sabudana_khichdi', 'potato', 150, 'G', false),
('sabudana_khichdi', 'green_chilli', 10, 'G', false), ('sabudana_khichdi', 'cumin_seeds', 3, 'G', false), ('sabudana_khichdi', 'ghee', 20, 'G', false),
('sabudana_khichdi', 'lemon', 1, 'PCS', false), ('sabudana_khichdi', 'sugar', 5, 'G', false), ('sabudana_khichdi', 'salt', 4, 'G', false),
('sabudana_khichdi', 'coriander_leaves', 5, 'G', false),

('methi_thepla', 'wheat_flour', 250, 'G', true), ('methi_thepla', 'fenugreek_leaves', 100, 'G', true), ('methi_thepla', 'gram_flour', 30, 'G', false),
('methi_thepla', 'curd', 60, 'G', false), ('methi_thepla', 'turmeric', 2, 'G', false), ('methi_thepla', 'red_chilli_powder', 3, 'G', false),
('methi_thepla', 'carom_seeds', 1, 'G', false), ('methi_thepla', 'cooking_oil', 30, 'ML', false), ('methi_thepla', 'salt', 5, 'G', false),

('egg_bhurji', 'eggs', 4, 'PCS', true), ('egg_bhurji', 'onion', 80, 'G', false), ('egg_bhurji', 'tomato', 80, 'G', false),
('egg_bhurji', 'green_chilli', 5, 'G', false), ('egg_bhurji', 'turmeric', 1, 'G', false), ('egg_bhurji', 'red_chilli_powder', 2, 'G', false),
('egg_bhurji', 'pav_bhaji_masala', 2, 'G', false), ('egg_bhurji', 'butter', 15, 'G', false), ('egg_bhurji', 'salt', 2, 'G', false),
('egg_bhurji', 'coriander_leaves', 5, 'G', false), ('egg_bhurji', 'pav', 4, 'PCS', false),

('tomato_rasam', 'tomato', 250, 'G', true), ('tomato_rasam', 'rasam_powder', 8, 'G', true), ('tomato_rasam', 'toor_dal', 50, 'G', false),
('tomato_rasam', 'tamarind', 10, 'G', false), ('tomato_rasam', 'garlic', 10, 'G', false), ('tomato_rasam', 'mustard_seeds', 2, 'G', false),
('tomato_rasam', 'cumin_seeds', 2, 'G', false), ('tomato_rasam', 'curry_leaves', 5, 'G', false), ('tomato_rasam', 'asafoetida', 0.5, 'G', false),
('tomato_rasam', 'cooking_oil', 10, 'ML', false), ('tomato_rasam', 'salt', 5, 'G', false), ('tomato_rasam', 'water', 600, 'ML', false),
('tomato_rasam', 'coriander_leaves', 5, 'G', false),

('veg_korma', 'cashews', 50, 'G', true), ('veg_korma', 'potato', 150, 'G', true), ('veg_korma', 'carrot', 100, 'G', false),
('veg_korma', 'french_beans', 100, 'G', false), ('veg_korma', 'green_peas', 100, 'G', false), ('veg_korma', 'cauliflower', 150, 'G', false),
('veg_korma', 'curd', 100, 'G', false), ('veg_korma', 'onion', 150, 'G', false), ('veg_korma', 'ginger_garlic_paste', 15, 'G', false),
('veg_korma', 'garam_masala', 4, 'G', false), ('veg_korma', 'coriander_powder', 4, 'G', false), ('veg_korma', 'cooking_oil', 30, 'ML', false),
('veg_korma', 'salt', 6, 'G', false),

('tandoori_chicken', 'chicken', 800, 'G', true), ('tandoori_chicken', 'curd', 200, 'G', true), ('tandoori_chicken', 'tandoori_masala', 15, 'G', true),
('tandoori_chicken', 'ginger_garlic_paste', 20, 'G', false), ('tandoori_chicken', 'lemon', 1, 'PCS', false), ('tandoori_chicken', 'kashmiri_chilli_powder', 5, 'G', false),
('tandoori_chicken', 'mustard_oil', 20, 'ML', false), ('tandoori_chicken', 'salt', 8, 'G', false), ('tandoori_chicken', 'onion', 100, 'G', false),

('veg_hakka_noodles', 'hakka_noodles', 200, 'G', true), ('veg_hakka_noodles', 'cabbage', 150, 'G', false), ('veg_hakka_noodles', 'carrot', 80, 'G', false),
('veg_hakka_noodles', 'capsicum', 80, 'G', false), ('veg_hakka_noodles', 'spring_onion', 30, 'G', false), ('veg_hakka_noodles', 'garlic', 10, 'G', false),
('veg_hakka_noodles', 'soy_sauce', 20, 'ML', false), ('veg_hakka_noodles', 'vinegar', 10, 'ML', false), ('veg_hakka_noodles', 'green_chilli_sauce', 15, 'ML', false),
('veg_hakka_noodles', 'black_pepper', 2, 'G', false), ('veg_hakka_noodles', 'cooking_oil', 30, 'ML', false), ('veg_hakka_noodles', 'salt', 4, 'G', false),

('veg_fried_rice', 'rice', 250, 'G', true), ('veg_fried_rice', 'carrot', 80, 'G', false), ('veg_fried_rice', 'french_beans', 60, 'G', false),
('veg_fried_rice', 'cabbage', 80, 'G', false), ('veg_fried_rice', 'spring_onion', 30, 'G', false), ('veg_fried_rice', 'garlic', 10, 'G', false),
('veg_fried_rice', 'soy_sauce', 15, 'ML', false), ('veg_fried_rice', 'vinegar', 5, 'ML', false), ('veg_fried_rice', 'black_pepper', 2, 'G', false),
('veg_fried_rice', 'cooking_oil', 30, 'ML', false), ('veg_fried_rice', 'salt', 4, 'G', false),

('chilli_paneer', 'paneer', 250, 'G', true), ('chilli_paneer', 'capsicum', 120, 'G', true), ('chilli_paneer', 'onion', 100, 'G', false),
('chilli_paneer', 'cornflour', 30, 'G', false), ('chilli_paneer', 'all_purpose_flour', 20, 'G', false), ('chilli_paneer', 'garlic', 15, 'G', false),
('chilli_paneer', 'ginger', 10, 'G', false), ('chilli_paneer', 'green_chilli', 10, 'G', false), ('chilli_paneer', 'soy_sauce', 15, 'ML', false),
('chilli_paneer', 'red_chilli_sauce', 15, 'ML', false), ('chilli_paneer', 'vinegar', 10, 'ML', false), ('chilli_paneer', 'tomato_ketchup', 15, 'G', false),
('chilli_paneer', 'spring_onion', 20, 'G', false), ('chilli_paneer', 'cooking_oil', 60, 'ML', false), ('chilli_paneer', 'salt', 3, 'G', false),

('gobi_manchurian', 'cauliflower', 400, 'G', true), ('gobi_manchurian', 'cornflour', 40, 'G', true), ('gobi_manchurian', 'all_purpose_flour', 40, 'G', false),
('gobi_manchurian', 'garlic', 15, 'G', false), ('gobi_manchurian', 'ginger', 10, 'G', false), ('gobi_manchurian', 'green_chilli', 10, 'G', false),
('gobi_manchurian', 'spring_onion', 30, 'G', false), ('gobi_manchurian', 'soy_sauce', 15, 'ML', false), ('gobi_manchurian', 'tomato_ketchup', 20, 'G', false),
('gobi_manchurian', 'red_chilli_sauce', 10, 'ML', false), ('gobi_manchurian', 'vinegar', 10, 'ML', false), ('gobi_manchurian', 'cooking_oil', 200, 'ML', false),
('gobi_manchurian', 'salt', 4, 'G', false),

('chicken_fried_rice', 'rice', 250, 'G', true), ('chicken_fried_rice', 'chicken_breast', 200, 'G', true), ('chicken_fried_rice', 'eggs', 2, 'PCS', false),
('chicken_fried_rice', 'carrot', 60, 'G', false), ('chicken_fried_rice', 'spring_onion', 30, 'G', false), ('chicken_fried_rice', 'garlic', 10, 'G', false),
('chicken_fried_rice', 'soy_sauce', 20, 'ML', false), ('chicken_fried_rice', 'black_pepper', 2, 'G', false), ('chicken_fried_rice', 'cooking_oil', 30, 'ML', false),
('chicken_fried_rice', 'salt', 4, 'G', false),

('schezwan_noodles', 'hakka_noodles', 200, 'G', true), ('schezwan_noodles', 'schezwan_sauce', 50, 'G', true), ('schezwan_noodles', 'cabbage', 100, 'G', false),
('schezwan_noodles', 'capsicum', 80, 'G', false), ('schezwan_noodles', 'carrot', 60, 'G', false), ('schezwan_noodles', 'spring_onion', 30, 'G', false),
('schezwan_noodles', 'garlic', 10, 'G', false), ('schezwan_noodles', 'soy_sauce', 10, 'ML', false), ('schezwan_noodles', 'vinegar', 5, 'ML', false),
('schezwan_noodles', 'cooking_oil', 30, 'ML', false), ('schezwan_noodles', 'salt', 3, 'G', false),

('hot_and_sour_soup', 'cornflour', 15, 'G', true), ('hot_and_sour_soup', 'vinegar', 15, 'ML', true), ('hot_and_sour_soup', 'cabbage', 80, 'G', false),
('hot_and_sour_soup', 'carrot', 60, 'G', false), ('hot_and_sour_soup', 'french_beans', 50, 'G', false), ('hot_and_sour_soup', 'mushroom', 80, 'G', false),
('hot_and_sour_soup', 'garlic', 10, 'G', false), ('hot_and_sour_soup', 'ginger', 5, 'G', false), ('hot_and_sour_soup', 'soy_sauce', 20, 'ML', false),
('hot_and_sour_soup', 'black_pepper', 2, 'G', false), ('hot_and_sour_soup', 'red_chilli_sauce', 10, 'ML', false), ('hot_and_sour_soup', 'water', 750, 'ML', false),
('hot_and_sour_soup', 'spring_onion', 20, 'G', false), ('hot_and_sour_soup', 'cooking_oil', 10, 'ML', false), ('hot_and_sour_soup', 'salt', 4, 'G', false),

('penne_arrabbiata', 'penne_pasta', 200, 'G', true), ('penne_arrabbiata', 'pasta_sauce', 250, 'G', true), ('penne_arrabbiata', 'garlic', 10, 'G', false),
('penne_arrabbiata', 'chilli_flakes', 2, 'G', false), ('penne_arrabbiata', 'olive_oil', 20, 'ML', false), ('penne_arrabbiata', 'basil_leaves', 5, 'G', false),
('penne_arrabbiata', 'salt', 5, 'G', false),

('white_sauce_pasta', 'macaroni', 200, 'G', true), ('white_sauce_pasta', 'milk', 400, 'ML', true), ('white_sauce_pasta', 'butter', 30, 'G', true),
('white_sauce_pasta', 'all_purpose_flour', 25, 'G', false), ('white_sauce_pasta', 'cheese', 50, 'G', false), ('white_sauce_pasta', 'sweet_corn', 80, 'G', false),
('white_sauce_pasta', 'capsicum', 80, 'G', false), ('white_sauce_pasta', 'mixed_herbs', 2, 'G', false), ('white_sauce_pasta', 'black_pepper', 2, 'G', false),
('white_sauce_pasta', 'salt', 4, 'G', false),

('margherita_pizza', 'pizza_base', 1, 'PCS', true), ('margherita_pizza', 'mozzarella', 150, 'G', true), ('margherita_pizza', 'pizza_sauce', 80, 'G', true),
('margherita_pizza', 'tomato', 80, 'G', false), ('margherita_pizza', 'basil_leaves', 5, 'G', false), ('margherita_pizza', 'olive_oil', 10, 'ML', false),
('margherita_pizza', 'oregano', 2, 'G', false),

('mushroom_risotto', 'arborio_rice', 250, 'G', true), ('mushroom_risotto', 'mushroom', 250, 'G', true), ('mushroom_risotto', 'onion', 80, 'G', false),
('mushroom_risotto', 'garlic', 10, 'G', false), ('mushroom_risotto', 'butter', 30, 'G', false), ('mushroom_risotto', 'parmesan', 40, 'G', false),
('mushroom_risotto', 'olive_oil', 20, 'ML', false), ('mushroom_risotto', 'black_pepper', 2, 'G', false), ('mushroom_risotto', 'salt', 4, 'G', false),
('mushroom_risotto', 'water', 900, 'ML', false),

('spaghetti_aglio_olio', 'spaghetti', 200, 'G', true), ('spaghetti_aglio_olio', 'garlic', 25, 'G', true), ('spaghetti_aglio_olio', 'olive_oil', 50, 'ML', true),
('spaghetti_aglio_olio', 'chilli_flakes', 2, 'G', false), ('spaghetti_aglio_olio', 'parsley', 5, 'G', false), ('spaghetti_aglio_olio', 'salt', 5, 'G', false),

('pesto_pasta', 'fusilli_pasta', 200, 'G', true), ('pesto_pasta', 'pesto', 80, 'G', true), ('pesto_pasta', 'cherry_tomato', 100, 'G', false),
('pesto_pasta', 'parmesan', 20, 'G', false), ('pesto_pasta', 'olive_oil', 10, 'ML', false), ('pesto_pasta', 'salt', 4, 'G', false),

('vegetable_lasagne', 'lasagne_sheets', 250, 'G', true), ('vegetable_lasagne', 'mozzarella', 200, 'G', true), ('vegetable_lasagne', 'pasta_sauce', 400, 'G', true),
('vegetable_lasagne', 'zucchini', 150, 'G', false), ('vegetable_lasagne', 'mushroom', 150, 'G', false), ('vegetable_lasagne', 'spinach', 150, 'G', false),
('vegetable_lasagne', 'milk', 400, 'ML', false), ('vegetable_lasagne', 'butter', 30, 'G', false), ('vegetable_lasagne', 'all_purpose_flour', 30, 'G', false),
('vegetable_lasagne', 'parmesan', 30, 'G', false), ('vegetable_lasagne', 'oregano', 2, 'G', false), ('vegetable_lasagne', 'salt', 5, 'G', false),

('veg_tacos', 'taco_shells', 6, 'PCS', true), ('veg_tacos', 'refried_beans', 200, 'G', true), ('veg_tacos', 'onion', 80, 'G', false),
('veg_tacos', 'tomato', 100, 'G', false), ('veg_tacos', 'lettuce', 60, 'G', false), ('veg_tacos', 'cheese', 60, 'G', false),
('veg_tacos', 'sour_cream', 60, 'G', false), ('veg_tacos', 'taco_seasoning', 10, 'G', false), ('veg_tacos', 'cooking_oil', 15, 'ML', false),
('veg_tacos', 'salt', 3, 'G', false),

('burrito_bowl', 'rice', 150, 'G', true), ('burrito_bowl', 'black_beans', 100, 'G', true), ('burrito_bowl', 'sweet_corn', 80, 'G', false),
('burrito_bowl', 'tomato', 100, 'G', false), ('burrito_bowl', 'onion', 50, 'G', false), ('burrito_bowl', 'avocado', 1, 'PCS', false),
('burrito_bowl', 'lemon', 1, 'PCS', false), ('burrito_bowl', 'salsa', 60, 'G', false), ('burrito_bowl', 'sour_cream', 50, 'G', false),
('burrito_bowl', 'cumin_powder', 2, 'G', false), ('burrito_bowl', 'coriander_leaves', 10, 'G', false), ('burrito_bowl', 'salt', 3, 'G', false),

('chicken_quesadilla', 'flour_tortillas', 4, 'PCS', true), ('chicken_quesadilla', 'chicken_breast', 200, 'G', true), ('chicken_quesadilla', 'cheese', 100, 'G', true),
('chicken_quesadilla', 'capsicum', 80, 'G', false), ('chicken_quesadilla', 'onion', 60, 'G', false), ('chicken_quesadilla', 'taco_seasoning', 8, 'G', false),
('chicken_quesadilla', 'butter', 15, 'G', false), ('chicken_quesadilla', 'salsa', 40, 'G', false), ('chicken_quesadilla', 'salt', 2, 'G', false),

('guacamole_nachos', 'avocado', 2, 'PCS', true), ('guacamole_nachos', 'nachos', 150, 'G', true), ('guacamole_nachos', 'onion', 40, 'G', false),
('guacamole_nachos', 'tomato', 60, 'G', false), ('guacamole_nachos', 'jalapeno', 15, 'G', false), ('guacamole_nachos', 'lemon', 1, 'PCS', false),
('guacamole_nachos', 'coriander_leaves', 5, 'G', false), ('guacamole_nachos', 'salt', 2, 'G', false),

('mexican_rice', 'rice', 250, 'G', true), ('mexican_rice', 'tomato_puree', 150, 'G', true), ('mexican_rice', 'onion', 60, 'G', false),
('mexican_rice', 'garlic', 10, 'G', false), ('mexican_rice', 'capsicum', 60, 'G', false), ('mexican_rice', 'sweet_corn', 60, 'G', false),
('mexican_rice', 'cumin_powder', 2, 'G', false), ('mexican_rice', 'paprika', 2, 'G', false), ('mexican_rice', 'cooking_oil', 20, 'ML', false),
('mexican_rice', 'salt', 5, 'G', false), ('mexican_rice', 'water', 400, 'ML', false),

('veg_cheese_sandwich', 'white_bread', 4, 'PCS', true), ('veg_cheese_sandwich', 'butter', 20, 'G', false), ('veg_cheese_sandwich', 'cucumber', 80, 'G', false),
('veg_cheese_sandwich', 'tomato', 80, 'G', false), ('veg_cheese_sandwich', 'onion', 40, 'G', false), ('veg_cheese_sandwich', 'potato', 100, 'G', false),
('veg_cheese_sandwich', 'cheese', 40, 'G', false), ('veg_cheese_sandwich', 'black_pepper', 1, 'G', false), ('veg_cheese_sandwich', 'salt', 1, 'G', false),

('french_toast', 'white_bread', 4, 'PCS', true), ('french_toast', 'eggs', 2, 'PCS', true), ('french_toast', 'milk', 100, 'ML', false),
('french_toast', 'sugar', 15, 'G', false), ('french_toast', 'cinnamon', 1, 'G', false), ('french_toast', 'butter', 20, 'G', false),
('french_toast', 'honey', 20, 'G', false),

('pancakes', 'all_purpose_flour', 200, 'G', true), ('pancakes', 'milk', 300, 'ML', true), ('pancakes', 'eggs', 1, 'PCS', false),
('pancakes', 'sugar', 25, 'G', false), ('pancakes', 'baking_powder', 8, 'G', false), ('pancakes', 'butter', 30, 'G', false),
('pancakes', 'honey', 40, 'G', false), ('pancakes', 'salt', 1, 'G', false),

('tomato_soup', 'tomato', 600, 'G', true), ('tomato_soup', 'onion', 60, 'G', false), ('tomato_soup', 'garlic', 10, 'G', false),
('tomato_soup', 'butter', 20, 'G', false), ('tomato_soup', 'fresh_cream', 40, 'ML', false), ('tomato_soup', 'sugar', 5, 'G', false),
('tomato_soup', 'black_pepper', 2, 'G', false), ('tomato_soup', 'salt', 4, 'G', false), ('tomato_soup', 'water', 300, 'ML', false),
('tomato_soup', 'basil_leaves', 3, 'G', false),

('grilled_chicken_salad', 'chicken_breast', 300, 'G', true), ('grilled_chicken_salad', 'lettuce', 150, 'G', true), ('grilled_chicken_salad', 'cucumber', 100, 'G', false),
('grilled_chicken_salad', 'cherry_tomato', 100, 'G', false), ('grilled_chicken_salad', 'olive_oil', 20, 'ML', false), ('grilled_chicken_salad', 'lemon', 1, 'PCS', false),
('grilled_chicken_salad', 'mixed_herbs', 2, 'G', false), ('grilled_chicken_salad', 'black_pepper', 2, 'G', false), ('grilled_chicken_salad', 'salt', 3, 'G', false),
('grilled_chicken_salad', 'honey', 10, 'G', false),

('overnight_oats', 'oats', 60, 'G', true), ('overnight_oats', 'milk', 150, 'ML', true), ('overnight_oats', 'curd', 50, 'G', false),
('overnight_oats', 'honey', 15, 'G', false), ('overnight_oats', 'banana', 1, 'PCS', false), ('overnight_oats', 'almonds', 10, 'G', false);

-- Fail the migration on a typo instead of silently dropping an ingredient or recipe.
DO $$
DECLARE
    missing text;
BEGIN
    SELECT string_agg(DISTINCT s.ingredient_key, ', ') INTO missing
    FROM seed_recipe_ingredients s
    LEFT JOIN ingredients i ON i.seed_key = s.ingredient_key
    WHERE i.id IS NULL;
    IF missing IS NOT NULL THEN
        RAISE EXCEPTION 'R__seed_recipes: unknown ingredient seed keys: %', missing;
    END IF;

    SELECT string_agg(DISTINCT s.recipe_key, ', ') INTO missing
    FROM seed_recipe_ingredients s
    LEFT JOIN seed_recipes r ON r.seed_key = s.recipe_key
    WHERE r.seed_key IS NULL;
    IF missing IS NOT NULL THEN
        RAISE EXCEPTION 'R__seed_recipes: ingredients listed for unknown recipes: %', missing;
    END IF;

    SELECT string_agg(r.seed_key, ', ') INTO missing
    FROM seed_recipes r
    WHERE NOT EXISTS (SELECT 1 FROM seed_recipe_ingredients s WHERE s.recipe_key = r.seed_key);
    IF missing IS NOT NULL THEN
        RAISE EXCEPTION 'R__seed_recipes: recipes without ingredients: %', missing;
    END IF;
END
$$;

INSERT INTO recipes (id, household_id, seed_key, name, description, cuisine, diet, meal_types,
                     prep_minutes, difficulty, servings, steps)
SELECT gen_random_uuid(), NULL, seed_key, name, description, cuisine, diet, meal_types,
       prep_minutes, difficulty, servings, steps
FROM seed_recipes
ON CONFLICT (seed_key) DO UPDATE SET
    name         = EXCLUDED.name,
    description  = EXCLUDED.description,
    cuisine      = EXCLUDED.cuisine,
    diet         = EXCLUDED.diet,
    meal_types   = EXCLUDED.meal_types,
    prep_minutes = EXCLUDED.prep_minutes,
    difficulty   = EXCLUDED.difficulty,
    servings     = EXCLUDED.servings,
    steps        = EXCLUDED.steps,
    updated_at   = now();

DELETE FROM recipe_ingredients ri
USING recipes r
WHERE ri.recipe_id = r.id
  AND r.seed_key IN (SELECT seed_key FROM seed_recipes);

INSERT INTO recipe_ingredients (recipe_id, ingredient_id, quantity, unit, is_essential)
SELECT r.id, i.id, s.quantity, s.unit, s.is_essential
FROM seed_recipe_ingredients s
JOIN recipes r ON r.seed_key = s.recipe_key
JOIN ingredients i ON i.seed_key = s.ingredient_key;
