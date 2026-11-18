[Console]::OutputEncoding=[Text.Encoding]::UTF8
$D="C:\Users\msalb\redesign-shots\themes"; New-Item -ItemType Directory -Force $D | Out-Null
cd C:\Users\msalb\redesign-shots
function Snap($n){ Start-Sleep 3; cmd /c "adb -s R58R52QMR7Z exec-out screencap -p > $D\$n.png"; adb -s R58R52QMR7Z shell uiautomator dump /sdcard/ui.xml | Out-Null; adb -s R58R52QMR7Z pull /sdcard/ui.xml "$D\$n.xml" | Out-Null }
$pal=@('أبيض','مخطوط','سماوي','زيتوني','ليلكي','وردي هادئ','فيروزي','عنبر')
$i=0
foreach($p in $pal){
  $i++
  .\tapxy.ps1 936 2290 | Out-Null; Start-Sleep 2
  .\tap.ps1 "الإعدادات" | Out-Null; Start-Sleep 3
  $r = .\tap.ps1 $p
  if("$r" -match "NOTFOUND"){ adb -s R58R52QMR7Z shell input swipe 540 900 540 1500 300; Start-Sleep 2; $r = .\tap.ps1 $p }
  "$p -> $r"
  Start-Sleep 2; .\tap.ps1 "نهاري" | Out-Null; .\tap.ps1 "إغلاق" 1 | Out-Null; Start-Sleep 2
  Snap "h$($i)_d"
  .\tapxy.ps1 342 2290 | Out-Null; Snap "l$($i)_d"
  .\tap.ps1 "التبديل إلى الوضع الليلي" | Out-Null; Snap "l$($i)_n"
  .\tapxy.ps1 936 2290 | Out-Null; Snap "h$($i)_n"
  .\tap.ps1 "التبديل إلى الوضع النهاري" | Out-Null; Start-Sleep 2
}
