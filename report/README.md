# Отчёт по семестровой работе

## Готовые файлы

| Файл | Что это |
|---|---|
| `Otchet_Pogoda_Kiselev.docx` | отчёт по семестровой работе (A4, Times New Roman 14, интервал 1.5) |
| `Zashchita_Poyasnenie_Kiselev.docx` | пояснение к защите простыми словами: какие технологии использованы, как всё работает, что говорить и что отвечать на вопросы |


## Как добавить скриншоты

Скриншоты делаются на телефоне и на ПК их нет. Чтобы они попали в отчёт:

1. Перекиньте три снимка в папку `report/images/` с такими именами:
   * `01-goroda.png` — экран «Мои города»;
   * `02-pogoda-goroda.png` — экран «Погода города»;
   * `03-rayony.png` — экран «Погода по районам».
2. Запустите генерацию:

```powershell
powershell -ExecutionPolicy Bypass -File report\make-docx.ps1
```

Скрипт сам подставит картинки в нужные места и перезапишет `Otchet_Pogoda_Kiselev.docx`.
Пока файлов нет, на их месте стоит заметная заглушка «МЕСТО ДЛЯ СКРИНШОТА».

## Как устроено

| Файл | Назначение |
|---|---|
| `build-report.ps1` | **текст отчёта**: титульный лист, цель, задачи, все разделы, вывод, источники |
| `defense-text.ps1` | **текст пояснения к защите** (простые слова, технологии, вопросы-ответы) |
| `make-docx.ps1` | генератор: собирает `.docx` напрямую в формате OOXML (Word не нужен) |

Текст правится в `build-report.ps1` или `defense-text.ps1`, после чего перезапускается генератор:

```powershell
# отчёт
powershell -ExecutionPolicy Bypass -File report\make-docx.ps1
# пояснение к защите
powershell -ExecutionPolicy Bypass -File report\make-docx.ps1 -Source defense-text.ps1 -OutFile report\Zashchita_Poyasnenie_Kiselev.docx
```

