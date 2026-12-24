#
# Musik-Anzeige: liest ueber Windows (Medien-Steuerung, wie bei den Lautstaerke-Tasten), was gerade laeuft
# (Spotify, Browser, ...), und schreibt es alle 0,4 s als eine JSON-Zeile. Cover als PNG in $CoverDir.
# Befehle ueber die Eingabe: "toggle|<app>", "next|<app>", "prev|<app>", "vol|<aenderung>|<app>" (lauter/leiser).
# Endet, wenn Minecraft endet.
# Nichts geht ins Internet, kein Login.
param([int]$ParentPid = 0, [string]$CoverDir = $env:TEMP)

$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = New-Object System.Text.UTF8Encoding $false
Add-Type -AssemblyName System.Runtime.WindowsRuntime
Add-Type -AssemblyName System.Drawing

$asTaskGeneric = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
    $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
function Await($op, [Type]$type) {
    $t = $asTaskGeneric.MakeGenericMethod($type).Invoke($null, @($op))
    if (-not $t.Wait(3000)) { return $null }
    return $t.Result
}

$null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime]
$null = [Windows.Storage.Streams.IRandomAccessStreamWithContentType, Windows.Storage.Streams, ContentType = WindowsRuntime]
$MgrType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]
$PropsType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties]
$StreamType = [Windows.Storage.Streams.IRandomAccessStreamWithContentType]
# per Reflection aufrufen: PowerShell selbst kann das WinRT-Objekt nicht in IInputStream umwandeln
$AsStreamForRead = [System.IO.WindowsRuntimeStreamExtensions].GetMethod('AsStreamForRead', [Type[]]@([Windows.Storage.Streams.IInputStream]))

$mgr = Await ($MgrType::RequestAsync()) $MgrType
if ($null -eq $mgr) { '{"error":"no media manager"}'; exit 1 }
New-Item -ItemType Directory -Force $CoverDir | Out-Null

# Cover: Mitte quadratisch ausschneiden, 128x128 PNG
function Save-Cover($props, [string]$file) {
    try {
        if ($null -eq $props.Thumbnail) { return $false }
        $ras = Await ($props.Thumbnail.OpenReadAsync()) $StreamType
        if ($null -eq $ras) { return $false }
        $stream = $AsStreamForRead.Invoke($null, @($ras))
        $mem = New-Object System.IO.MemoryStream
        $stream.CopyTo($mem)
        $mem.Position = 0
        $img = [System.Drawing.Image]::FromStream($mem)
        $size = [Math]::Min($img.Width, $img.Height)
        $bmp = New-Object System.Drawing.Bitmap 128, 128
        $g = [System.Drawing.Graphics]::FromImage($bmp)
        $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
        $src = New-Object System.Drawing.Rectangle ([int](($img.Width - $size) / 2)), ([int](($img.Height - $size) / 2)), $size, $size
        $g.DrawImage($img, (New-Object System.Drawing.Rectangle 0, 0, 128, 128), $src, [System.Drawing.GraphicsUnit]::Pixel)
        $bmp.Save($file, [System.Drawing.Imaging.ImageFormat]::Png)
        $g.Dispose(); $bmp.Dispose(); $img.Dispose(); $mem.Dispose(); $stream.Dispose()
        return $true
    } catch { return $false }
}

# Lautstaerke eines Players (Windows-Lautstaerkemixer, nur dieses Programm, nicht das Spiel). Wird erst beim ersten
# "vol|<aenderung>|<app>" uebersetzt. Antwort: {"volume":{"app":...,"level":0..1}} (-1 = kein Ton von dem Programm).
$VolSrc = @'
using System;
using System.Diagnostics;
using System.Runtime.InteropServices;

namespace M02Vol {
    [ComImport, Guid("BCDE0395-E52F-467C-8E3D-C4579291692E")] class MMDeviceEnumeratorCo {}

    [Guid("A95664D2-9614-4F35-A746-DE8DB63617E6"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    interface IMMDeviceEnumerator {
        int EnumAudioEndpoints(int dataFlow, int stateMask, out IntPtr devices);
        [PreserveSig] int GetDefaultAudioEndpoint(int dataFlow, int role, out IMMDevice endpoint);
    }

    [Guid("D666063F-1587-4E43-81F1-B948E807363F"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    interface IMMDevice {
        [PreserveSig] int Activate(ref Guid iid, int clsCtx, IntPtr activationParams, [MarshalAs(UnmanagedType.IUnknown)] out object result);
    }

    [Guid("77AA99A0-1BD6-484F-8BC7-2C654C9A9B6F"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    interface IAudioSessionManager2 {
        int GetAudioSessionControl(IntPtr a, int b, out IntPtr c);
        int GetSimpleAudioVolume(IntPtr a, int b, out IntPtr c);
        [PreserveSig] int GetSessionEnumerator(out IAudioSessionEnumerator sessions);
    }

    [Guid("E2F5BB11-0570-40CA-ACDD-3AA01277DEE8"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    interface IAudioSessionEnumerator {
        [PreserveSig] int GetCount(out int count);
        [PreserveSig] int GetSession(int index, out IAudioSessionControl2 session);
    }

    [Guid("bfb7ff88-7239-4fc9-8fa2-07c950be9c6d"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    interface IAudioSessionControl2 {
        int GetState(out int s);
        int GetDisplayName(out IntPtr s);
        int SetDisplayName(IntPtr s, IntPtr g);
        int GetIconPath(out IntPtr s);
        int SetIconPath(IntPtr s, IntPtr g);
        int GetGroupingParam(out Guid g);
        int SetGroupingParam(IntPtr g, IntPtr c);
        int RegisterAudioSessionNotification(IntPtr n);
        int UnregisterAudioSessionNotification(IntPtr n);
        int GetSessionIdentifier(out IntPtr s);
        int GetSessionInstanceIdentifier(out IntPtr s);
        [PreserveSig] int GetProcessId(out uint pid);
    }

    [Guid("87CE5498-68D6-44E5-9215-6DA47EF883D8"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    interface ISimpleAudioVolume {
        [PreserveSig] int SetMasterVolume(float level, ref Guid context);
        [PreserveSig] int GetMasterVolume(out float level);
    }

    public static class AppVolume {
        // Namen aus der App-Kennung: "Spotify.exe" -> Spotify, "SpotifyAB.SpotifyMusic_x!Spotify" -> Spotify / SpotifyAB...
        static string[] Names(string app) {
            string a = app ?? "";
            string extra = "";
            int bang = a.IndexOf('!');
            if (bang >= 0) { extra = a.Substring(bang + 1); a = a.Substring(0, bang); }
            if (a.EndsWith(".exe", StringComparison.OrdinalIgnoreCase)) a = a.Substring(0, a.Length - 4);
            return new string[] { a, extra };
        }

        static bool Matches(string process, string[] names) {
            foreach (string n in names) {
                if (n.Length == 0) continue;
                if (string.Equals(n, process, StringComparison.OrdinalIgnoreCase)) return true;
                if (process.Length >= 4 && n.IndexOf(process, StringComparison.OrdinalIgnoreCase) >= 0) return true;
            }
            return false;
        }

        // Lautstaerke aller Ton-Sitzungen dieses Programms um delta aendern (in 5-%-Schritten); neue Lautstaerke oder -1
        public static float Change(string app, float delta) {
            string[] names = Names(app);
            IMMDeviceEnumerator en = (IMMDeviceEnumerator)(new MMDeviceEnumeratorCo());
            IMMDevice dev;
            if (en.GetDefaultAudioEndpoint(0, 1, out dev) != 0 || dev == null) return -1f;
            Guid iid = typeof(IAudioSessionManager2).GUID;
            object o;
            if (dev.Activate(ref iid, 23, IntPtr.Zero, out o) != 0 || o == null) return -1f;
            IAudioSessionEnumerator sessions;
            if (((IAudioSessionManager2)o).GetSessionEnumerator(out sessions) != 0 || sessions == null) return -1f;
            int count;
            sessions.GetCount(out count);
            float result = -1f;
            Guid ctx = Guid.Empty;
            for (int i = 0; i < count; i++) {
                IAudioSessionControl2 c;
                if (sessions.GetSession(i, out c) != 0 || c == null) continue;
                uint pid;
                if (c.GetProcessId(out pid) != 0 || pid == 0) continue;
                string pname;
                try { pname = Process.GetProcessById((int)pid).ProcessName; } catch { continue; }
                if (!Matches(pname, names)) continue;
                ISimpleAudioVolume v = c as ISimpleAudioVolume;
                if (v == null) continue;
                float cur;
                if (v.GetMasterVolume(out cur) != 0) continue;
                float next = cur;
                if (delta != 0f) {
                    next = (float)(Math.Round((cur + delta) * 20.0) / 20.0);
                    next = Math.Max(0f, Math.Min(1f, next));
                    v.SetMasterVolume(next, ref ctx);
                }
                result = Math.Max(result, next);
            }
            return result;
        }
    }
}
'@
$volReady = $false
function Set-AppVolume([string]$app, [float]$delta) {
    if (-not $script:volReady) {
        Add-Type -TypeDefinition $VolSrc -Language CSharp
        $script:volReady = $true
    }
    return [M02Vol.AppVolume]::Change($app, $delta)
}

$covers = @{}   # "app|titel|kuenstler" -> Datei ("" = kein Cover)
# Eingabe ohne Warten lesen ([Console]::In.ReadLineAsync blockiert in Windows PowerShell)
$stdin = [Console]::OpenStandardInput()
$buf = New-Object byte[] 512
$pending = $stdin.ReadAsync($buf, 0, $buf.Length)
$text = ''
$tick = 0

while ($true) {
    if ($ParentPid -gt 0 -and ($tick % 10) -eq 0 -and -not (Get-Process -Id $ParentPid -ErrorAction SilentlyContinue)) { exit 0 }
    $tick++

    # Befehle von der Mod (eine Zeile je Befehl)
    $lines = @()
    while ($pending.IsCompleted) {
        $n = $pending.Result
        if ($n -le 0) { exit 0 }   # Eingabe zu = Minecraft weg
        $text += [System.Text.Encoding]::UTF8.GetString($buf, 0, $n)
        $pending = $stdin.ReadAsync($buf, 0, $buf.Length)
    }
    while ($text.Contains("`n")) {
        $i = $text.IndexOf("`n")
        $lines += $text.Substring(0, $i).Trim()
        $text = $text.Substring($i + 1)
    }
    foreach ($line in $lines) {
        if ($line.StartsWith('vol|')) {
            # lauter/leiser: "vol|0.050|Spotify.exe"
            $v = $line.Split('|', 3)
            $level = -1.0
            try {
                $level = Set-AppVolume $v[2] ([float]::Parse($v[1], [Globalization.CultureInfo]::InvariantCulture))
            } catch { $level = -1.0 }
            $vj = ConvertTo-Json -InputObject ([ordered]@{ volume = [ordered]@{ app = $v[2]; level = [Math]::Round([double]$level, 3) } }) -Compress
            [Console]::Out.WriteLine($vj)
            [Console]::Out.Flush()
            continue
        }
        $parts = $line.Split('|', 2)
        try {
            foreach ($s in $mgr.GetSessions()) {
                if ($parts.Count -gt 1 -and $parts[1] -ne '' -and $s.SourceAppUserModelId -ne $parts[1]) { continue }
                switch ($parts[0]) {
                    'toggle' { $null = Await ($s.TryTogglePlayPauseAsync()) ([bool]) }
                    'next' { $null = Await ($s.TrySkipNextAsync()) ([bool]) }
                    'prev' { $null = Await ($s.TrySkipPreviousAsync()) ([bool]) }
                }
                break
            }
        } catch { }
    }

    $list = New-Object System.Collections.ArrayList
    try {
        $current = $mgr.GetCurrentSession()
        $currentId = if ($null -ne $current) { $current.SourceAppUserModelId } else { '' }
        foreach ($s in $mgr.GetSessions()) {
            $p = Await ($s.TryGetMediaPropertiesAsync()) $PropsType
            if ($null -eq $p) { continue }
            $tl = $s.GetTimelineProperties()
            $status = [string]$s.GetPlaybackInfo().PlaybackStatus
            $dur = ($tl.EndTime - $tl.StartTime).TotalSeconds
            $pos = ($tl.Position - $tl.StartTime).TotalSeconds
            if ($status -eq 'Playing' -and $tl.LastUpdatedTime.Year -gt 2000) {
                $pos += ([DateTimeOffset]::Now - $tl.LastUpdatedTime).TotalSeconds
            }
            if ($dur -gt 0) { $pos = [Math]::Max(0, [Math]::Min($dur, $pos)) } else { $pos = 0 }
            $key = "$($s.SourceAppUserModelId)|$($p.Title)|$($p.Artist)"
            if (-not $covers.ContainsKey($key)) {
                $file = Join-Path $CoverDir ("cover_" + [Math]::Abs($key.GetHashCode()) + ".png")
                $covers[$key] = if (Save-Cover $p $file) { $file } else { '' }
                # alte Cover wegraeumen (die neuesten 12 bleiben)
                Get-ChildItem $CoverDir -Filter 'cover_*.png' | Sort-Object LastWriteTime -Descending | Select-Object -Skip 12 | Remove-Item -Force -ErrorAction SilentlyContinue
                if ($covers.Count -gt 64) { $covers = @{} }
            }
            [void]$list.Add([ordered]@{
                app = $s.SourceAppUserModelId; title = $p.Title; artist = $p.Artist; album = $p.AlbumTitle
                status = $status; pos = [Math]::Round($pos, 2); dur = [Math]::Round($dur, 2)
                current = ($s.SourceAppUserModelId -eq $currentId); cover = $covers[$key]
            })
        }
    } catch { }
    $json = ConvertTo-Json -InputObject ([ordered]@{ sessions = $list.ToArray() }) -Compress -Depth 4
    [Console]::Out.WriteLine($json)
    [Console]::Out.Flush()
    Start-Sleep -Milliseconds 400
}
