package com.example.cp470_project.data;

import com.example.cp470_project.model.Difficulty;
import com.example.cp470_project.model.Recipe;

import java.util.Arrays;
import java.util.List;

/**
 * Starter recipes inserted when the database is first created.
 * Maybe if time: later replace/augment with a recipe API (e.g. Spoonacular or TheMealDB).
 *
 * Note: "halal" here means "halal-friendly" (no pork/alcohol); meat must still be halal-certified.
 */
final class SeedData {

    private SeedData() {
    }

    static List<Recipe> recipes() {
        return Arrays.asList(
                new Recipe.Builder("Scrambled Eggs")
                        .cuisine("American").difficulty(Difficulty.EASY).cookTime(10)
                        .diet(true, true, true)
                        .ingredients("egg", "milk", "butter", "salt", "pepper")
                        .steps("Crack 3 eggs into a bowl, add a splash of milk and a pinch of salt and pepper, then whisk until smooth.",
                                "Melt a knob of butter in a non-stick pan over medium-low heat.",
                                "Pour in the eggs and let them sit for 1 minute until they begin to set at the edges.",
                                "Gently push the eggs around the pan with a spatula for 2 minutes until softly set.",
                                "Take the pan off the heat while the eggs still look slightly wet and serve immediately.")
                        .build(),

                new Recipe.Builder("Tomato Basil Pasta")
                        .cuisine("Italian").difficulty(Difficulty.EASY).cookTime(25)
                        .diet(true, false, true)
                        .ingredients("pasta", "tomato", "garlic", "basil", "olive oil", "cheese")
                        .steps("Bring a large pot of salted water to a boil and cook the pasta for 10 minutes, or until al dente.",
                                "While the pasta cooks, dice 4 tomatoes and thinly slice 2 cloves of garlic.",
                                "Warm olive oil in a pan and gently fry the garlic for 1 minute without browning.",
                                "Add the tomatoes and simmer for 8 minutes until they break down into a sauce.",
                                "Drain the pasta, toss it through the sauce with torn basil leaves, and top with grated cheese.")
                        .build(),

                new Recipe.Builder("Chicken Fried Rice")
                        .cuisine("Chinese").difficulty(Difficulty.MEDIUM).cookTime(30)
                        .diet(false, false, true)
                        .ingredients("rice", "chicken", "egg", "carrot", "onion", "soy sauce", "oil")
                        .steps("Cut the chicken into small cubes and dice the carrot and onion.",
                                "Heat oil in a wok over high heat and cook the chicken for 6 minutes until golden and cooked through. Set it aside.",
                                "Stir-fry the carrot and onion for 3 minutes.",
                                "Push the vegetables aside, scramble 2 eggs in the empty space, then mix everything together.",
                                "Add cold cooked rice, the chicken and soy sauce. Stir-fry for 4 minutes until piping hot.")
                        .build(),

                new Recipe.Builder("Grilled Cheese Sandwich")
                        .cuisine("American").difficulty(Difficulty.EASY).cookTime(10)
                        .diet(true, false, true)
                        .ingredients("bread", "cheese", "butter")
                        .steps("Butter one side of each slice of bread.",
                                "Place one slice butter-side down in a pan, layer the cheese on top, then cover with the second slice butter-side up.",
                                "Cook over medium heat for 3 minutes until the bottom is golden brown.",
                                "Flip carefully and cook for another 3 minutes until the cheese has melted.",
                                "Slice in half and serve hot.")
                        .build(),

                new Recipe.Builder("Banana Smoothie")
                        .cuisine("Drinks").difficulty(Difficulty.EASY).cookTime(5)
                        .diet(true, true, true)
                        .ingredients("banana", "milk", "yogurt", "honey")
                        .steps("Peel 2 ripe bananas and break them into chunks.",
                                "Add the banana, a cup of milk, a few spoons of yogurt and a drizzle of honey to a blender.",
                                "Blend for 1 minute until completely smooth.",
                                "Pour into glasses and serve straight away.")
                        .build(),

                new Recipe.Builder("Vegetable Stir Fry")
                        .cuisine("Chinese").difficulty(Difficulty.EASY).cookTime(20)
                        .diet(true, false, true)
                        .ingredients("broccoli", "carrot", "bell pepper", "onion", "garlic", "soy sauce", "rice", "oil")
                        .steps("Start cooking the rice according to the packet instructions, usually about 15 minutes.",
                                "Cut the broccoli into florets and slice the carrot, bell pepper and onion into thin strips.",
                                "Heat oil in a wok over high heat and fry the garlic for 30 seconds.",
                                "Add the vegetables and stir-fry for 5 minutes, keeping them crisp.",
                                "Splash in soy sauce, toss to coat and serve over the rice.")
                        .build(),

                new Recipe.Builder("Chicken Curry")
                        .cuisine("Indian").difficulty(Difficulty.MEDIUM).cookTime(45)
                        .diet(false, true, true)
                        .ingredients("chicken", "onion", "tomato", "garlic", "ginger", "curry powder", "coconut milk", "rice", "oil")
                        .steps("Finely chop the onion, garlic and ginger, and cut the chicken into bite-sized pieces.",
                                "Fry the onion in oil over medium heat for 8 minutes until soft and golden.",
                                "Stir in the garlic, ginger and curry powder and cook for 1 minute until fragrant.",
                                "Add the chicken and brown it on all sides for 5 minutes.",
                                "Add chopped tomatoes and coconut milk, then simmer for 20 minutes until the chicken is tender.",
                                "Serve the curry with steamed rice.")
                        .build(),

                new Recipe.Builder("Greek Salad")
                        .cuisine("Greek").difficulty(Difficulty.EASY).cookTime(15)
                        .diet(true, true, true)
                        .ingredients("cucumber", "tomato", "red onion", "feta cheese", "olive", "olive oil", "lemon")
                        .steps("Chop the cucumber and tomatoes into chunks and thinly slice the red onion.",
                                "Combine the vegetables in a large bowl with a handful of olives.",
                                "Whisk olive oil with a squeeze of lemon juice and a pinch of salt.",
                                "Pour the dressing over the salad, crumble feta cheese on top and serve.")
                        .build(),

                new Recipe.Builder("Mashed Potatoes")
                        .cuisine("American").difficulty(Difficulty.EASY).cookTime(30)
                        .diet(true, true, true)
                        .ingredients("potato", "butter", "milk", "salt")
                        .steps("Peel the potatoes and cut them into even chunks.",
                                "Boil the potatoes in salted water for 20 minutes until a knife slides in easily.",
                                "Drain well and let them steam dry for 2 minutes.",
                                "Mash with butter and warm milk until smooth, then season with salt to taste.")
                        .build(),

                new Recipe.Builder("Beef Tacos")
                        .cuisine("Mexican").difficulty(Difficulty.MEDIUM).cookTime(30)
                        .diet(false, true, true)
                        .ingredients("ground beef", "corn tortilla", "lettuce", "tomato", "cheese", "onion", "chili powder")
                        .steps("Dice the onion and tomato and shred the lettuce.",
                                "Brown the ground beef with the onion in a hot pan for 8 minutes, breaking it up as it cooks.",
                                "Stir in chili powder and a splash of water and simmer for 5 minutes.",
                                "Warm the tortillas in a dry pan for 30 seconds on each side.",
                                "Fill each tortilla with beef, lettuce, tomato and cheese.")
                        .build(),

                new Recipe.Builder("Pasta Carbonara")
                        .cuisine("Italian").difficulty(Difficulty.HARD).cookTime(35)
                        .diet(false, false, false)
                        .ingredients("pasta", "egg", "bacon", "parmesan cheese", "pepper")
                        .steps("Cook the pasta in salted boiling water for 10 minutes until al dente.",
                                "Meanwhile, fry diced bacon in a pan for 6 minutes until crisp.",
                                "Whisk 3 eggs with the grated parmesan and plenty of black pepper.",
                                "Reserve a cup of pasta water, then drain the pasta and add it to the bacon pan off the heat.",
                                "Quickly stir in the egg mixture, adding pasta water a little at a time until silky. Work fast so the eggs do not scramble.")
                        .build(),

                new Recipe.Builder("Apple Crumble")
                        .cuisine("British").difficulty(Difficulty.MEDIUM).cookTime(50)
                        .diet(true, false, true)
                        .ingredients("apple", "flour", "butter", "sugar", "oats", "cinnamon")
                        .steps("Preheat the oven to 190°C (375°F).",
                                "Peel, core and slice 4 apples, toss with cinnamon and a spoon of sugar, and spread them in a baking dish.",
                                "Rub the butter into the flour until it looks like breadcrumbs, then stir in the oats and remaining sugar.",
                                "Scatter the crumble over the apples.",
                                "Bake for 35 minutes until golden and bubbling, then let it cool for 5 minutes before serving.")
                        .build()
        );
    }
}
