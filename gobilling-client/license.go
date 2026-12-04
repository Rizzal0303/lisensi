package license

import (
	"bytes"
	"crypto/sha256"
	"encoding/hex"
	"encoding/json"
	"errors"
	"net"
	"net/http"
	"os"
	"strings"
	"sync"
	"time"
)

type VerifyResult struct {
	Valid            bool   `json:"valid"`
	Status           string `json:"status"`
	Message          string `json:"message"`
	ClientName       string `json:"client_name"`
	HWID             string `json:"hwid"`
	ExpiresAt        string `json:"expires_at"`
	RemainingDays    *int   `json:"remaining_days"`
	RemainingSeconds *int64 `json:"remaining_seconds"`
	RemainingText    string `json:"remaining_text"`
}

// MachineHWID menghasilkan ID unik perangkat/server GoBilling berbasis hostname + MAC Address.
func MachineHWID() string {
	host, _ := os.Hostname()
	mac := ""
	if ifaces, err := net.Interfaces(); err == nil {
		for _, iface := range ifaces {
			if len(iface.HardwareAddr) > 0 && (iface.Flags&net.FlagLoopback) == 0 {
				mac = iface.HardwareAddr.String()
				break
			}
		}
	}
	sum := sha256.Sum256([]byte(host + "|" + mac))
	return "HW-" + strings.ToUpper(hex.EncodeToString(sum[:6]))
}

// Verify menghubungi server PHP+MySQL (api.php?action=verify) untuk memvalidasi lisensi.
func Verify(apiPHPUrl, licenseKey string) (*VerifyResult, error) {
	cleanURL := strings.TrimSpace(apiPHPUrl)
	sep := "?"
	if strings.Contains(cleanURL, "?") {
		sep = "&"
	}
	endpoint := cleanURL + sep + "action=verify"

	payload, _ := json.Marshal(map[string]string{
		"license_key": strings.TrimSpace(licenseKey),
		"hwid":        MachineHWID(),
	})

	client := &http.Client{Timeout: 10 * time.Second}
	resp, err := client.Post(endpoint, "application/json", bytes.NewReader(payload))
	if err != nil {
		return nil, err
	}
	defer resp.Body.Close()

	var result VerifyResult
	if err := json.NewDecoder(resp.Body).Decode(&result); err != nil {
		return nil, err
	}
	if !result.Valid {
		return &result, errors.New(result.Message)
	}
	return &result, nil
}

// Middleware membungkus router HTTP GoBilling agar otomatis memvalidasi lisensi.
// Cache otomatis menyesuaikan sisa waktu lisensi (maksimal 60 detik) sehingga lisensi hitungan menit/jam tetap akurat.
func Middleware(apiPHPUrl, licenseKey string, next http.Handler) http.Handler {
	var (
		mu         sync.RWMutex
		cached     *VerifyResult
		cacheUntil time.Time
	)

	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		mu.RLock()
		fresh := cached != nil && cached.Valid && time.Now().Before(cacheUntil)
		mu.RUnlock()

		if !fresh {
			res, err := Verify(apiPHPUrl, licenseKey)
			ttl := 60 * time.Second
			if res != nil && res.RemainingSeconds != nil && *res.RemainingSeconds < 60 {
				ttl = time.Duration(*res.RemainingSeconds) * time.Second
			}
			mu.Lock()
			cached = res
			cacheUntil = time.Now().Add(ttl)
			mu.Unlock()

			if err != nil || res == nil || !res.Valid {
				w.Header().Set("Content-Type", "application/json")
				w.WriteHeader(http.StatusPaymentRequired)
				msg := "Lisensi GoBilling tidak valid atau sudah kadaluarsa."
				if err != nil {
					msg = err.Error()
				}
				_ = json.NewEncoder(w).Encode(map[string]any{
					"ok":      false,
					"message": msg,
				})
				return
			}
		}

		next.ServeHTTP(w, r)
	})
}
