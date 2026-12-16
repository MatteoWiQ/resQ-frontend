param([string]$Url, [string]$Token = "", [int]$N = 50)
$h = @{}; if ($Token) { $h.Authorization = "Bearer $Token" }
Invoke-RestMethod $Url -Headers $h | Out-Null
$t = 1..$N | % { (Measure-Command { Invoke-RestMethod $Url -Headers $h | Out-Null }).TotalMilliseconds } | sort
"{0}  prom={1:N1} ms  p95={2:N1} ms" -f $Url, ($t | measure -Average).Average, $t[[int]($N*0.95)-1]