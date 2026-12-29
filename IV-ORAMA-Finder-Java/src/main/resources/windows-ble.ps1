# Windows PowerShell 5.1 - WinRT advertisement watcher, real radio events only.
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
[Console]::OutputEncoding = New-Object System.Text.UTF8Encoding($false)
$watcher = $null
$subscribed = $false
try {
    Add-Type -AssemblyName System.Runtime.WindowsRuntime
    $null = [Windows.Devices.Bluetooth.Advertisement.BluetoothLEAdvertisementWatcher, Windows.Devices.Bluetooth, ContentType=WindowsRuntime]
    $null = [Windows.Devices.Bluetooth.Advertisement.BluetoothLEScanningMode, Windows.Devices.Bluetooth, ContentType=WindowsRuntime]
    $null = [Windows.Storage.Streams.DataReader, Windows.Storage.Streams, ContentType=WindowsRuntime]
    # Paired devices are optional. Never block or prevent radio scanning if unavailable.
    try {
        $null = [Windows.Devices.Bluetooth.BluetoothLEDevice, Windows.Devices.Bluetooth, ContentType=WindowsRuntime]
        $null = [Windows.Devices.Bluetooth.BluetoothDevice, Windows.Devices.Bluetooth, ContentType=WindowsRuntime]
        $null = [Windows.Devices.Enumeration.DeviceInformation, Windows.Devices.Enumeration, ContentType=WindowsRuntime]
        $null = [Windows.Devices.Enumeration.DeviceInformationKind, Windows.Devices.Enumeration, ContentType=WindowsRuntime]
        $null = [Windows.Devices.Enumeration.DeviceInformationCollection, Windows.Devices.Enumeration, ContentType=WindowsRuntime]
        $asTask = [System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
            $_.Name -eq 'AsTask' -and $_.IsGenericMethodDefinition -and $_.GetParameters().Count -eq 1 -and
            $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1'
        } | Select-Object -First 1
        if($null -eq $asTask){throw 'WinRT async conversion unavailable'}
        $convert = $asTask.MakeGenericMethod([Windows.Devices.Enumeration.DeviceInformationCollection])
        $selectors = @(
            [Windows.Devices.Bluetooth.BluetoothLEDevice]::GetDeviceSelectorFromPairingState($true),
            [Windows.Devices.Bluetooth.BluetoothDevice]::GetDeviceSelectorFromPairingState($true)
        )
        foreach($selector in $selectors){
            try {
                $op=[Windows.Devices.Enumeration.DeviceInformation]::FindAllAsync($selector,[string[]]@('System.Devices.Aep.DeviceAddress'),[Windows.Devices.Enumeration.DeviceInformationKind]::AssociationEndpoint)
                $task=$convert.Invoke($null,@($op))
                if(-not $task.Wait(2500)){throw 'Pairing query timeout'}
                foreach($device in $task.Result){
                    if(-not $device.Pairing.IsPaired){continue}
                    $address=[string]$device.Properties['System.Devices.Aep.DeviceAddress']
                    if($address -notmatch '^(?:[0-9A-Fa-f]{12}|(?:[0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}|(?:[0-9A-Fa-f]{2}-){5}[0-9A-Fa-f]{2})$'){continue}
                    $name=[Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes([string]$device.Name))
                    [Console]::WriteLine((@('PAIR',$address,$name) -join "`t"))
                }
            }catch{[Console]::WriteLine('PAIRS_UNAVAILABLE')}
        }
    }catch{[Console]::WriteLine('PAIRS_UNAVAILABLE')}
    $watcher = [Windows.Devices.Bluetooth.Advertisement.BluetoothLEAdvertisementWatcher]::new()
    $watcher.ScanningMode = [Windows.Devices.Bluetooth.Advertisement.BluetoothLEScanningMode]::Active
    Register-ObjectEvent -InputObject $watcher -EventName Received -SourceIdentifier Finder.Advertisement | Out-Null
    $subscribed = $true
    $watcher.Start()
    if ([string]$watcher.Status -eq 'Aborted') { throw 'Bluetooth watcher aborted' }
    [Console]::WriteLine('READY')
    $timer=[Diagnostics.Stopwatch]::StartNew()
    while($timer.Elapsed.TotalSeconds -lt 30) {
        if([string]$watcher.Status -eq 'Aborted'){throw 'Bluetooth watcher aborted'}
        $event = Wait-Event -SourceIdentifier Finder.Advertisement -Timeout 1
        if($null -eq $event){continue}
        try {
            $argsReceived=$event.SourceEventArgs
            if($null -eq $argsReceived -and $event.SourceArgs.Count -ge 2){$argsReceived=$event.SourceArgs[1]}
            if($null -eq $argsReceived){continue}
            $adv=$argsReceived.Advertisement
            $address=('{0:X12}' -f [uint64]$argsReceived.BluetoothAddress)
            if($address -eq '000000000000'){continue}
            $name=[Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes([string]$adv.LocalName))
            $apple=0; $appleHex=''; $manufacturers=@()
            foreach($m in $adv.ManufacturerData){
                $reader=[Windows.Storage.Streams.DataReader]::FromBuffer($m.Data)
                try{
                    $bytes=New-Object byte[] ([int]$m.Data.Length)
                    $reader.ReadBytes($bytes)
                    $hex=[BitConverter]::ToString($bytes).Replace('-','')
                    $manufacturers+=('0x{0:X4}:{1}' -f [uint16]$m.CompanyId,$hex)
                    if($m.CompanyId -eq 76){$apple=1;$appleHex=$hex}
                }finally{$reader.Dispose()}
            }
            $tx=''
            try{if($null -ne $argsReceived.TransmitPowerLevelInDBm){$tx=[string]$argsReceived.TransmitPowerLevelInDBm}}catch{}
            $fields=@('OBS',[DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds(),$address,[int]$argsReceived.RawSignalStrengthInDBm,$name,$apple,$appleHex,($manufacturers -join ';'),$tx)
            [Console]::WriteLine(($fields -join "`t"))
        }finally{Remove-Event -EventIdentifier $event.EventIdentifier -ErrorAction SilentlyContinue}
    }
}catch{
    [Console]::WriteLine('ERROR '+$_.Exception.Message)
    exit 1
}finally{
    if($null -ne $watcher){try{$watcher.Stop()}catch{}}
    if($subscribed){Unregister-Event -SourceIdentifier Finder.Advertisement -ErrorAction SilentlyContinue}
}
