Сюда положите скриншоты приложения с именами:

  01-goroda.png        — экран «Мои города»
  02-pogoda-goroda.png — экран «Погода города»
  03-rayony.png        — экран «Погода по районам»

После этого запустите генерацию отчёта:

  powershell -ExecutionPolicy Bypass -File report\build-report.ps1

Готовый файл: report\Otchet_Pogoda_Kiselev.docx
Если картинки не найдены, в отчёте на их месте будет заметная заглушка.
