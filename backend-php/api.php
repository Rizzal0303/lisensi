<?php
declare(strict_types=1);

header('Content-Type: application/json; charset=utf-8');
header('X-Content-Type-Options: nosniff');

// Muat .env jika ada di folder yang sama
$envFile = __DIR__ . '/.env';
if (is_readable($envFile)) {
    foreach (file($envFile, FILE_IGNORE_NEW_LINES | FILE_SKIP_EMPTY_LINES) ?: [] as $line) {
        $line = trim($line);
        if ($line === '' || str_starts_with($line, '#') || !str_contains($line, '=')) continue;
        [$k, $v] = explode('=', $line, 2);
        $k = trim($k);
        $v = trim(trim($v), "\"'");
        if ($k !== '' && getenv($k) === false) putenv("$k=$v");
    }
}

function env(string $key, string $default = ''): string {
    $v = getenv($key);
    return $v === false ? $default : (string) $v;
}

function respond(int $code, array $data): void {
    http_response_code($code);
    echo json_encode($data, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
    exit;
}

function checkAdmin(): void {
    $secret = env('API_SECRET');
    if ($secret === '') {
        respond(503, ['ok' => false, 'message' => 'API_SECRET belum diatur di server (.env).']);
    }
    $auth = $_SERVER['HTTP_AUTHORIZATION'] ?? '';
    $token = stripos($auth, 'Bearer ') === 0 ? trim(substr($auth, 7)) : trim((string) ($_SERVER['HTTP_X_API_KEY'] ?? ''));
    if ($token === '' || !hash_equals($secret, $token)) {
        respond(401, ['ok' => false, 'message' => 'Token API salah atau kosong.']);
    }
}

/**
 * Memecah string multi-HWID (dipisah koma, titik koma, atau baris baru) menjadi daftar bersih unik.
 * @return string[]
 */
function parseHwidList(string $raw): array {
    $parts = preg_split('/[\s,;]+/', trim($raw)) ?: [];
    $seen = [];
    $out = [];
    foreach ($parts as $part) {
        $item = substr(trim($part), 0, 128);
        if ($item === '') continue;
        $norm = strtoupper($item);
        if (isset($seen[$norm])) continue;
        $seen[$norm] = true;
        $out[] = $item;
    }
    return $out;
}

/**
 * Mencocokkan 1 HWID perangkat dengan daftar HWID yang diizinkan (aman dari partial match).
 * @param string[] $allowedHwids
 */
function hwidListMatches(array $allowedHwids, string $incomingHwid): bool {
    $target = strtoupper(trim($incomingHwid));
    if ($target === '') return false;
    foreach ($allowedHwids as $allowed) {
        if (hash_equals(strtoupper(trim($allowed)), $target)) {
            return true;
        }
    }
    return false;
}

function durationToSeconds(int $value, string $unit): int {
    if ($value <= 0 || $unit === 'lifetime') {
        return 0;
    }
    return match ($unit) {
        'minutes', 'minute', 'm' => $value * 60,
        'hours', 'hour', 'h'     => $value * 3600,
        default                  => $value * 86400, // days
    };
}

function formatRemaining(int $seconds): string {
    if ($seconds <= 0) return '0 detik';
    $days = intdiv($seconds, 86400);
    $hours = intdiv($seconds % 86400, 3600);
    $minutes = intdiv($seconds % 3600, 60);
    $secs = $seconds % 60;

    if ($days > 0) {
        return $hours > 0 ? "$days hari $hours jam" : "$days hari";
    }
    if ($hours > 0) {
        return $minutes > 0 ? "$hours jam $minutes menit" : "$hours jam";
    }
    if ($minutes > 0) {
        return $secs > 0 && $minutes < 5 ? "$minutes menit $secs detik" : "$minutes menit";
    }
    return "$secs detik";
}

try {
    $dsn = sprintf('mysql:host=%s;dbname=%s;charset=utf8mb4', env('DB_HOST', '127.0.0.1'), env('DB_NAME', 'gobilling_license'));
    $pdo = new PDO($dsn, env('DB_USER', 'root'), env('DB_PASS', ''), [
        PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
        PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
        PDO::ATTR_EMULATE_PREPARES => false,
    ]);

    $action = (string) ($_GET['action'] ?? '');
    $body = json_decode(file_get_contents('php://input') ?: '', true) ?: [];

    // 1. Cek Koneksi MySQL
    if ($action === 'ping') {
        checkAdmin();
        $total = (int) $pdo->query('SELECT COUNT(*) FROM licenses')->fetchColumn();
        respond(200, ['ok' => true, 'message' => 'Terhubung ke MySQL', 'total' => $total]);
    }

    // 2. Buat & Simpan Lisensi Baru (mendukung multi-HWID dipisah koma + menit, jam, hari, lifetime)
    if ($action === 'create' && $_SERVER['REQUEST_METHOD'] === 'POST') {
        checkAdmin();
        $key = strtoupper(trim((string) ($body['license_key'] ?? '')));
        $client = trim((string) ($body['client_name'] ?? ''));
        $hwids = parseHwidList((string) ($body['hwid'] ?? ''));

        $unit = strtolower(trim((string) ($body['duration_unit'] ?? 'days')));
        $value = isset($body['duration_value'])
            ? max(0, (int) $body['duration_value'])
            : max(0, (int) ($body['duration_days'] ?? 30));

        if ($key === '' || $client === '' || empty($hwids)) {
            respond(422, ['ok' => false, 'message' => 'Kode lisensi, nama klien, dan minimal 1 HWID wajib diisi.']);
        }
        if (!in_array($unit, ['minutes', 'hours', 'days', 'lifetime'], true)) {
            respond(422, ['ok' => false, 'message' => 'Satuan waktu harus minutes, hours, days, atau lifetime.']);
        }

        $cek = $pdo->prepare('SELECT id FROM licenses WHERE license_key = ? LIMIT 1');
        $cek->execute([$key]);
        if ($cek->fetch()) {
            respond(409, ['ok' => false, 'message' => 'Kode lisensi sudah ada di database.']);
        }

        $seconds = durationToSeconds($value, $unit);
        $expiresAt = $seconds > 0 ? gmdate('Y-m-d H:i:s', time() + $seconds) : null;
        $storedHwids = implode(', ', $hwids);

        $stmt = $pdo->prepare('INSERT INTO licenses (license_key, client_name, hwid, status, expires_at) VALUES (?, ?, ?, ?, ?)');
        $stmt->execute([$key, substr($client, 0, 120), $storedHwids, 'active', $expiresAt]);

        $row = $pdo->prepare('SELECT * FROM licenses WHERE license_key = ? LIMIT 1');
        $row->execute([$key]);
        respond(200, ['ok' => true, 'message' => 'Lisensi tersimpan', 'data' => $row->fetch()]);
    }

    // 3. Validasi Lisensi Client (Untuk GoBilling — mencocokkan 1 HWID mesin dengan daftar HWID di MySQL)
    if ($action === 'verify' && $_SERVER['REQUEST_METHOD'] === 'POST') {
        $key = strtoupper(trim((string) ($body['license_key'] ?? '')));
        $hwid = trim((string) ($body['hwid'] ?? ''));
        if ($key === '' || $hwid === '') {
            respond(422, ['valid' => false, 'status' => 'invalid', 'message' => 'Kode lisensi dan HWID wajib diisi.']);
        }

        $stmt = $pdo->prepare('SELECT * FROM licenses WHERE license_key = ? LIMIT 1');
        $stmt->execute([$key]);
        $lic = $stmt->fetch();

        if (!$lic) {
            respond(200, ['valid' => false, 'status' => 'invalid', 'message' => 'Lisensi tidak terdaftar.']);
        }
        if ($lic['status'] !== 'active') {
            respond(200, ['valid' => false, 'status' => $lic['status'], 'message' => 'Lisensi tidak aktif (' . $lic['status'] . ').', 'client_name' => $lic['client_name']]);
        }

        $remainingDays = null;
        $remainingSeconds = null;
        $remainingText = 'Lifetime';

        if (!empty($lic['expires_at'])) {
            $exp = strtotime($lic['expires_at'] . ' UTC');
            $now = time();
            if ($exp !== false && $exp <= $now) {
                $pdo->prepare("UPDATE licenses SET status = 'expired' WHERE id = ?")->execute([$lic['id']]);
                respond(200, [
                    'valid' => false,
                    'status' => 'expired',
                    'message' => 'Lisensi sudah kadaluarsa.',
                    'client_name' => $lic['client_name'],
                    'expires_at' => $lic['expires_at'],
                    'remaining_seconds' => 0,
                    'remaining_text' => 'Kadaluarsa',
                ]);
            }
            if ($exp !== false) {
                $remainingSeconds = max(1, $exp - $now);
                $remainingDays = (int) floor($remainingSeconds / 86400);
                $remainingText = formatRemaining($remainingSeconds);
            }
        }

        $allowedHwids = parseHwidList((string) ($lic['hwid'] ?? ''));
        if (empty($allowedHwids)) {
            // Fallback untuk data lama yang masih NULL
            $pdo->prepare('UPDATE licenses SET hwid = ? WHERE id = ?')->execute([substr($hwid, 0, 128), $lic['id']]);
            $allowedHwids = [$hwid];
        } elseif (!hwidListMatches($allowedHwids, $hwid)) {
            respond(200, [
                'valid' => false,
                'status' => 'hwid_mismatch',
                'message' => 'Perangkat/HWID tidak terdaftar pada lisensi ini.',
                'client_name' => $lic['client_name'],
                'allowed_hwids' => $allowedHwids,
            ]);
        }

        respond(200, [
            'valid' => true,
            'status' => 'active',
            'message' => 'Lisensi valid dan aktif.',
            'client_name' => $lic['client_name'],
            'hwid' => $hwid,
            'allowed_hwids' => $allowedHwids,
            'expires_at' => $lic['expires_at'],
            'remaining_days' => $remainingDays,
            'remaining_seconds' => $remainingSeconds,
            'remaining_text' => $remainingText,
        ]);
    }

    // 4. Ambil Daftar Lisensi
    if ($action === 'list') {
        checkAdmin();
        $rows = $pdo->query('SELECT * FROM licenses ORDER BY id DESC LIMIT 100')->fetchAll();
        respond(200, ['ok' => true, 'data' => $rows]);
    }

    // 5. Ubah Status (active / inactive)
    if ($action === 'toggle' && $_SERVER['REQUEST_METHOD'] === 'POST') {
        checkAdmin();
        $key = strtoupper(trim((string) ($body['license_key'] ?? '')));
        $status = ($body['status'] ?? '') === 'inactive' ? 'inactive' : 'active';
        $pdo->prepare('UPDATE licenses SET status = ? WHERE license_key = ?')->execute([$status, $key]);
        $row = $pdo->prepare('SELECT * FROM licenses WHERE license_key = ? LIMIT 1');
        $row->execute([$key]);
        respond(200, ['ok' => true, 'message' => 'Status diperbarui', 'data' => $row->fetch()]);
    }

    // 6. Perpanjang Masa Aktif Lisensi (menit, jam, hari, atau lifetime)
    if ($action === 'extend' && $_SERVER['REQUEST_METHOD'] === 'POST') {
        checkAdmin();
        $key = strtoupper(trim((string) ($body['license_key'] ?? '')));
        $makeLifetime = (bool) ($body['make_lifetime'] ?? false);
        $unit = strtolower(trim((string) ($body['extra_unit'] ?? 'days')));
        $value = isset($body['extra_value'])
            ? (int) $body['extra_value']
            : (int) ($body['extra_days'] ?? 30);

        if ($key === '') {
            respond(422, ['ok' => false, 'message' => 'Kode lisensi wajib diisi.']);
        }

        $cek = $pdo->prepare('SELECT * FROM licenses WHERE license_key = ? LIMIT 1');
        $cek->execute([$key]);
        $existing = $cek->fetch();
        if (!$existing) {
            respond(404, ['ok' => false, 'message' => 'Lisensi tidak ditemukan.']);
        }

        if ($makeLifetime || $unit === 'lifetime') {
            $pdo->prepare("UPDATE licenses SET expires_at = NULL, status = 'active' WHERE license_key = ?")
                ->execute([$key]);
            $msg = 'Lisensi diperpanjang menjadi Lifetime.';
        } else {
            if (!in_array($unit, ['minutes', 'hours', 'days'], true)) {
                respond(422, ['ok' => false, 'message' => 'Satuan perpanjangan harus minutes, hours, atau days.']);
            }
            $seconds = durationToSeconds($value, $unit);
            if ($seconds < 60 || $seconds > 3650 * 86400) {
                respond(422, ['ok' => false, 'message' => 'Durasi perpanjangan minimal 1 menit dan maksimal 3650 hari.']);
            }
            $now = time();
            $currentExp = !empty($existing['expires_at']) ? strtotime($existing['expires_at'] . ' UTC') : false;
            $baseTs = ($currentExp !== false && $currentExp > $now) ? $currentExp : $now;
            $newExp = gmdate('Y-m-d H:i:s', $baseTs + $seconds);

            $pdo->prepare("UPDATE licenses SET expires_at = ?, status = 'active' WHERE license_key = ?")
                ->execute([$newExp, $key]);
            $unitLabel = match ($unit) {
                'minutes' => 'menit',
                'hours'   => 'jam',
                default   => 'hari',
            };
            $msg = "Lisensi diperpanjang +$value $unitLabel.";
        }

        $cek->execute([$key]);
        respond(200, ['ok' => true, 'message' => $msg, 'data' => $cek->fetch()]);
    }

    // 7. Perbarui Daftar HWID Lisensi (tambah / ganti / hapus salah satu perangkat)
    if ($action === 'update_hwid' && $_SERVER['REQUEST_METHOD'] === 'POST') {
        checkAdmin();
        $key = strtoupper(trim((string) ($body['license_key'] ?? '')));
        $hwids = parseHwidList((string) ($body['hwid'] ?? ''));

        if ($key === '' || empty($hwids)) {
            respond(422, ['ok' => false, 'message' => 'Kode lisensi dan minimal 1 HWID wajib diisi.']);
        }

        $cek = $pdo->prepare('SELECT id FROM licenses WHERE license_key = ? LIMIT 1');
        $cek->execute([$key]);
        if (!$cek->fetch()) {
            respond(404, ['ok' => false, 'message' => 'Lisensi tidak ditemukan.']);
        }

        $storedHwids = implode(', ', $hwids);
        $pdo->prepare('UPDATE licenses SET hwid = ? WHERE license_key = ?')->execute([$storedHwids, $key]);

        $row = $pdo->prepare('SELECT * FROM licenses WHERE license_key = ? LIMIT 1');
        $row->execute([$key]);
        respond(200, [
            'ok' => true,
            'message' => 'Daftar HWID diperbarui (' . count($hwids) . ' perangkat)',
            'data' => $row->fetch(),
        ]);
    }

    // 8. Hapus Lisensi
    if ($action === 'delete' && $_SERVER['REQUEST_METHOD'] === 'POST') {
        checkAdmin();
        $key = strtoupper(trim((string) ($body['license_key'] ?? '')));
        $pdo->prepare('DELETE FROM licenses WHERE license_key = ?')->execute([$key]);
        respond(200, ['ok' => true, 'message' => 'Lisensi dihapus']);
    }

    respond(404, ['ok' => false, 'message' => 'Action API tidak dikenal.']);
} catch (Throwable $e) {
    error_log('[GoBilling API] ' . $e->getMessage());
    respond(500, ['ok' => false, 'message' => 'Kesalahan server / koneksi MySQL.']);
}