# The Spiritual Shop + Pandit Ji Partner — पूरा सेटअप गाइड

इस प्रोजेक्ट में दोनों Android ऐप, Firebase रूल्स, Admin Panel और Web App का पूरा पैक शामिल है:

## 1. इस पैक में क्या-क्या है
- **Customer App (`app/`)** — पैकेज: `com.thespiritualshop.app` (केवल ग्राहकों के लिए: लॉगिन, साइन अप, पूजा सामग्री शॉपिंग, पंडित जी बुकिंग)
- **Pandit Ji Partner App (`panditji/`)** — पैकेज: `com.thespiritualshop.panditji` (पंडित जी लॉगिन, साइन अप, नया रजिस्ट्रेशन, लॉगआउट, ऑनलाइन/ऑफलाइन, मासिक अर्निंग कैलेंडर व चार्ट, वॉलेट, बैंक व UPI/UPI लिंक, रियल-टाइम बुकिंग नोटिफिकेशन व आने का समय चुनकर कन्फर्म करना)
- **Firebase Setup:** `firestore.rules`, `firestore.indexes.json`, `storage.rules`, `firebase.json`, `.firebaserc`
- **Cloud Functions (`functions/`):** बैकएंड फ़ंक्शन
- **Admin Panel (`admin-panel/`):** पंडित जी अप्रूवल, बैंक/UPI सत्यापन व ऑर्डर प्रबंधन
- **Web App (`web-react/`):** वेब स्टोरफ्रंट
- **Auto APK Builder (`.github/workflows/build-apk.yml`):** GitHub पर पुश करते ही दोनों APK अपने-आप बिल्ड, साइन और **GitHub Releases** में अपलोड हो जाते हैं

> नोट: दोनों Android ऐप एक ही Firebase प्रोजेक्ट (`the-spiritual-shop-6a89e`) से लाइव जुड़े हैं और अलग-अलग पैकेज नाम होने से एक ही फ़ोन में साथ-साथ इंस्टॉल हो सकते हैं।

## 2. दोनों APK और पूरा पैक कैसे डाउनलोड करें
1. AI Studio में **GitHub** बटन से यह प्रोजेक्ट अपने GitHub रिपॉज़िटरी के `main` ब्रांच पर पुश करें।
2. **जरूरी (एक बार करें):** AI Studio सुरक्षा के कारण `app/google-services.json` को GitHub पर पुश नहीं करता। इसलिए GitHub रिपॉज़िटरी में जाएँ:
   - **Settings → Secrets and variables → Actions → New repository secret**
   - Name: **`GOOGLE_SERVICES_JSON`**
   - Secret: AI Studio में `app/google-services.json` फ़ाइल खोलकर उसका पूरा JSON टेक्स्ट पेस्ट करें और **Add secret** दबाएँ।
3. GitHub रिपॉज़िटरी में **Actions → Build Android Debug APKs** रन करें / **Re-run all jobs** दबाएँ।
4. **Releases → Latest → Assets** से ये सभी फ़ाइलें सीधे डाउनलोड करें:
   - `The-Spiritual-Shop-Customer-debug-build-*.apk`
   - `The-Spiritual-Shop-PanditJi-Partner-debug-build-*.apk`
   - `firestore.rules`
   - `firestore.indexes.json`
   - `SETUP_GUIDE_HINDI.md`
5. पूरा सोर्स कोड डाउनलोड करने के लिए GitHub में **Code → Download ZIP** (या AI Studio से **Export ZIP**) चुनें।

## 3. Firebase Rules अपडेट करना (एक बार करना ज़रूरी है)
### तरीका A — Firebase Console से
1. Firebase Console में प्रोजेक्ट **`the-spiritual-shop-6a89e`** खोलें।
2. **Firestore Database → Rules** पर जाएँ।
3. `firestore.rules` फ़ाइल का पूरा टेक्स्ट कॉपी करके पेस्ट करें और **Publish** दबाएँ।

### तरीका B — कमांड लाइन से (Firebase CLI)
```bash
firebase deploy --only firestore:rules,firestore:indexes
```

## 4. अपने कंप्यूटर पर दोनों APK खुद बिल्ड करना (वैकल्पिक)
Android Studio (Java 17) में प्रोजेक्ट खोलें या टर्मिनल में चलाएँ:
```bash
./gradlew :app:assembleDebug :panditji:assembleDebug
```
बने हुए APK यहाँ मिलेंगे:
- Customer App: `app/build/outputs/apk/debug/app-debug.apk`
- Pandit Ji Partner App: `panditji/build/outputs/apk/debug/panditji-debug.apk`

## 5. नोटिफिकेशन के लिए महत्वपूर्ण बात
- दोनों ऐप इंस्टॉल करने के बाद **Pandit Ji Partner App** में पहली बार लॉगिन करते समय **Notification Permission** को **Allow** करें।
- **Profile → Send Test Notification Alert** दबाकर फोन पर नोटिफिकेशन तुरंत टेस्ट कर सकते हैं।
- जब ग्राहक **Customer App** से किसी अप्रूव्ड पंडित जी को पूजा बुक करेगा, तो **Pandit Ji Partner App** में लाइव अलर्ट व हाई-प्रायोरिटी नोटिफिकेशन पहुँच जाएगा।
