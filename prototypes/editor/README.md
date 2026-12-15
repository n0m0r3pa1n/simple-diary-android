# Проба на редактора

Отделен проект, не е част от приложението. Изводът е в `docs/REDESIGN.md`, т. 17.

- `Markdown.kt`: логиката за знаците, без Android. Тестове: `./gradlew test`
- `SpanEditor.kt` + `QuietEditable.kt`: избраният вариант (Б)
- `ComposeEditor.kt`: двата отпаднали варианта (А и В)
- `EditorTest.kt`: едни и същи 20 теста за трите варианта, през истинска системна клавиатура (`ProbeIme`). Тестовете я правят текуща клавиатура на устройството, затова ги пускай на емулатор.

Вариантът се избира при пускане:

```bash
adb shell am start -n com.nmp90.editorprobe/probe.MainActivity --es v b
```
