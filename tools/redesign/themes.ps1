[Console]::OutputEncoding=[Text.Encoding]::UTF8
$D="C:\Users\msalb\redesign-shots\themes"; New-Item -ItemType Directory -Force $D | Out-Null
cd C:\Users\msalb\redesign-shots
function Snap($n){
  Start-Sleep 3
  $ok=$false
  for($retry=0;$retry -lt 3;$retry++){
    adb -s R58R52QMR7Z shell uiautomator dump /sdcard/ui.xml | Out-Null
    adb -s R58R52QMR7Z pull /sdcard/ui.xml "$D\$n.xml" | Out-Null
    try { [xml]$xml=Get-Content -Encoding UTF8 "$D\$n.xml"; $ok=$null -ne $xml.hierarchy } catch { $ok=$false }
    if($ok){break}
    Start-Sleep 1
  }
  if(!$ok){throw "Invalid UI dump for $n"}
  $expected=if($n.StartsWith('h')){'القرآن الكريم'}else{'الاستماع إلى القرآن'}
  $labels=@($xml.SelectNodes('//node') | ForEach-Object {$_.text; $_.'content-desc'})
  if($expected -notin $labels){throw "Wrong screen for $n ($expected missing)"}
  cmd /c "adb -s R58R52QMR7Z exec-out screencap -p > $D\$n.png"
}
$pal=@('أبيض','مخطوط','سماوي','زيتوني','ليلكي','وردي هادئ','فيروزي','عنبر')
$i=0
foreach($p in $pal){
  $i++
  .\tapxy.ps1 936 2290 | Out-Null; Start-Sleep -Milliseconds 300
  .\tap.ps1 "الإعدادات" | Out-Null; Start-Sleep 1
  $r = .\tap.ps1 $p
  if("$r" -match "NOTFOUND"){ adb -s R58R52QMR7Z shell input swipe 540 900 540 1500 300; Start-Sleep -Milliseconds 300; $r = .\tap.ps1 $p }
  "$p -> $r"
  Start-Sleep -Milliseconds 300; .\tap.ps1 "نهاري" | Out-Null; .\tap.ps1 "إغلاق" 1 | Out-Null; Start-Sleep -Milliseconds 300
  Snap "h$($i)_d"
  .\tapxy.ps1 342 2290 | Out-Null; Snap "l$($i)_d"
  .\tap.ps1 "التبديل إلى الوضع الليلي" | Out-Null; Snap "l$($i)_n"
  .\tapxy.ps1 936 2290 | Out-Null; Snap "h$($i)_n"
  .\tap.ps1 "التبديل إلى الوضع النهاري" | Out-Null; Start-Sleep -Milliseconds 300
}
