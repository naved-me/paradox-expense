# Paradox — Offline SMS & UPI Expense Tracker

[![Download Paradox v0.7 APK](https://img.shields.io/badge/Download_APK-Paradox_v0.7.0-1D4ED8?style=for-the-badge&logo=android)](https://github.com/naved-me/paradox-expense/raw/main/releases/Paradox-v0.7.apk)

👉 **[Click here to download Paradox-v0.7.apk](https://github.com/naved-me/paradox-expense/raw/main/releases/Paradox-v0.7.apk)** (`v0.7.0` • ~2 MB)  
**Made by:** Naved

Paradox is a privacy-first, 100% offline Android expense tracker. It automatically reads **Indian bank/UPI SMS** for debits and **GPay / PhonePe / Paytm notifications** for incoming credits, categorises transactions with self-learning rules, and shows your **Daily Budget Allowance** on a resizable, transparent home screen widget.

## Features
- **Automatic SMS & UPI Parsing:** Extracts amount (`₹` / `Rs.` / `INR`), debit/credit, merchant/UPI VPA, and account hint while filtering out OTPs, failed alerts, and promotional messages.
- **GPay / UPI Notification Reader:** Captures incoming credit notifications (e.g. *"Rahul paid you ₹500"*) and deduplicates them against bank SMS within ±3 minutes.
- **Unknown Queue & Auto-Learning Rules:** Unmatched transactions land in **Unknown**. Assigning a group can automatically save a rule for future transactions.
- **Cycle Switcher & Spend Breakdown:** Browse current and past budget cycles with a color-coded category donut chart.
- **Resizable, Transparent Home Widget:** Adapts across compact, `2×3`, `2×4`, and large home screen sizes with `0–100%` opacity and Light/Dark/System themes + custom accent color picker.
- **100% Offline:** Declares no `INTERNET` permission—your financial data never leaves your phone.

## First-Time Setup (Android 13+)
When installing an APK outside Google Play, Android locks `READ_SMS` and `Notification Access` under **Restricted Settings** by default:
1. Install **Paradox-v0.7.apk** on your phone.
2. Open **Settings → Apps → Paradox**.
3. Tap **⋮** (top-right) → **Allow restricted settings**.
4. Open **Paradox** and grant **SMS permission**, then enable **GPay / UPI Notification Reader** in the **Settings** tab.
