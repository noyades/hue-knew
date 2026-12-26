# Hue Knew

An Android trivia game to play alongside a board. Roll the die, tap a color on the wheel, get a question, say your answer out loud,
then reveal the real one and mark whether you got it. No true/false, no multiple choice.

| Color | Topic |
| --- | --- |
| Blue | Geography |
| Yellow | History |
| Green | Science & Nature |
| Pink | Entertainment |
| Purple | Arts & Literature |
| Orange | Sports & Leisure |

To change a topic, edit the `Category` list at the top of
`app/src/main/java/com/hueknew/Questions.kt`.

## Run it

Open this folder in Android Studio, connect a phone with USB debugging on, and press Run.
It needs Android 8.0 or later.

## Questions

The built-in questions are in `app/src/main/assets/questions/`, one file per color, one
question per line:

    What is the capital of Peru? | Lima

Questions don't repeat until every question of that color has been answered.

## Adding questions without releasing a new app

The app checks this file about once a week:
https://github.com/noyades/hue-knew-questions/blob/main/questions.txt

Edit it on GitHub, or clone that repository into a `question-updates` folder here, edit
`questions.txt`, then commit and push. The tests check that copy too when it's present. To see changes right away, open **Question bank** in the app
and press **Save and update now**.

To use a different file, paste its https:// link on that screen, or change `hueknew.questionsUrl`
in `gradle.properties` and rebuild.

If a download fails or contains no questions, the app keeps what it already has.

## Tests

    ./gradlew :app:testDebugUnitTest

The tests check the question files for duplicates, broken lines, yes/no and multiple-choice
wording, and questions that contain their own answer. Run them after editing the built-in files.

## Browser version

Open `HueKnew-browser.html` to play the same game in a browser. It is a separate copy of the design
in `browser/template.html`; run `python browser/build.py` to rebuild it with the latest questions
(it reads `question-updates/`, a checkout of the hue-knew-questions repo).
