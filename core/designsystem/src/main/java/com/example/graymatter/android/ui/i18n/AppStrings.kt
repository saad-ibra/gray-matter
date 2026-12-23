package com.example.graymatter.android.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Lightweight, instant-switching string bundle for interface localization.
 * Covers core Settings, Security & Back up, Download your data, Language,
 * Appearance, and common navigation actions across 31+ languages.
 */
data class AppStrings(
    val settings: String = "Settings",
    val management: String = "Management",
    val system: String = "System",
    val support: String = "Support",
    val templateManagement: String = "Template Management",
    val lookupManagement: String = "Lookup Management",
    val tagManagement: String = "Tag Management",
    val lookupSearchEngine: String = "Lookup Search Engine",
    val replayTutorial: String = "Replay Tutorial",
    val securityAndBackup: String = "Security & Back up",
    val securityAndBackupSubtitle: String = "App lock, encrypted backups & data export",
    val appearance: String = "Appearance",
    val appearanceSubtitle: String = "Theme & display",
    val interfaceLanguage: String = "Interface Language",
    val recentlyDeleted: String = "Recently Deleted",
    val recentlyDeletedSubtitle: String = "Restore or remove deleted items",
    val getInTouch: String = "Get in Touch",
    val helpUsImprove: String = "Help Us Improve",
    val securitySection: String = "SECURITY",
    val appLock: String = "App Lock",
    val appLockSubtitle: String = "Require biometric or device credential to open the app",
    val screenSecurity: String = "Screen Security",
    val screenSecuritySubtitle: String = "Hide app content in recents and block screenshots",
    val libraryEncryption: String = "Library Encryption",
    val libraryEncryptionSubtitle: String = "Hardware-backed AES-256 encryption",
    val encryptedBackupsSection: String = "ENCRYPTED BACKUPS",
    val masterPassword: String = "Master Password",
    val masterPasswordSet: String = "Used to encrypt portable backups",
    val masterPasswordMissing: String = "Required for encrypted backups",
    val setPassword: String = "Set",
    val changePassword: String = "Change",
    val automaticBackups: String = "Automatic Backups",
    val backupsScheduled: String = "Backups are scheduled",
    val backupsDisabled: String = "Backups are disabled",
    val frequency: String = "Frequency",
    val timeOfDay: String = "Time of day",
    val keepBackups: String = "Keep Backups",
    val backupNow: String = "Backup Now",
    val backingUp: String = "Backing up...",
    val restore: String = "Restore",
    val restoring: String = "Restoring...",
    val localBackups: String = "LOCAL BACKUPS",
    val downloadYourData: String = "Download your data",
    val downloadUnencryptedTitle: String = "DOWNLOAD YOUR DATA (UNENCRYPTED)",
    val downloadUnencryptedWarning: String = "Exports your library as a plain .zip file (Markdown & images) without encryption. Unlike encrypted backups, anyone with this file can read your data.",
    val downloadDataButton: String = "Download Unencrypted ZIP",
    val searchLanguages: String = "Search languages...",
    val systemDefault: String = "System Default",
    val followDeviceLanguage: String = "Follow device language",
    val theme: String = "Theme",
    val light: String = "Light",
    val dark: String = "Dark",
    val display: String = "Display",
    val keepScreenAwake: String = "Keep Screen Awake",
    val keepScreenAwakeSubtitle: String = "Prevent the device from sleeping while using the app",
    val back: String = "Back",
    val save: String = "Save",
    val cancel: String = "Cancel",
    val delete: String = "Delete",
    val confirm: String = "Confirm",
    val help: String = "Help",
    val gotIt: String = "Got it",
    val onLabel: String = "On",
    val offLabel: String = "Off"
)

val englishStrings = AppStrings()

val LocalAppStrings = staticCompositionLocalOf { englishStrings }

fun stringsForLanguage(tag: String): AppStrings {
    val base = tag.lowercase()
    return when {
        base.startsWith("es") -> AppStrings(
            settings = "Ajustes", management = "Gestión", system = "Sistema", support = "Soporte",
            templateManagement = "Gestión de plantillas", lookupManagement = "Gestión de consultas",
            tagManagement = "Gestión de etiquetas", lookupSearchEngine = "Motor de búsqueda",
            replayTutorial = "Repetir tutorial", securityAndBackup = "Seguridad y copia",
            securityAndBackupSubtitle = "Bloqueo, copias cifradas y exportación",
            appearance = "Apariencia", appearanceSubtitle = "Tema y pantalla",
            interfaceLanguage = "Idioma de la interfaz", recentlyDeleted = "Eliminados recientemente",
            recentlyDeletedSubtitle = "Restaurar o eliminar elementos",
            getInTouch = "Contacto", helpUsImprove = "Ayúdanos a mejorar",
            securitySection = "SEGURIDAD", appLock = "Bloqueo de app",
            screenSecurity = "Seguridad de pantalla", libraryEncryption = "Cifrado de biblioteca",
            encryptedBackupsSection = "COPIAS CIFRADAS", masterPassword = "Contraseña maestra",
            automaticBackups = "Copias automáticas", backupNow = "Hacer copia ahora", restore = "Restaurar",
            downloadYourData = "Descargar tus datos",
            downloadUnencryptedTitle = "DESCARGAR TUS DATOS (SIN CIFRAR)",
            downloadUnencryptedWarning = "Exporta tu biblioteca como un archivo .zip sin cifrar (Markdown e imágenes). A diferencia de las copias cifradas, cualquiera con este archivo puede leer tus datos.",
            downloadDataButton = "Descargar ZIP sin cifrar",
            searchLanguages = "Buscar idiomas...", systemDefault = "Predeterminado del sistema",
            theme = "Tema", light = "Claro", dark = "Oscuro", display = "Pantalla",
            keepScreenAwake = "Mantener pantalla encendida",
            back = "Atrás", save = "Guardar", cancel = "Cancelar", delete = "Eliminar", confirm = "Confirmar",
            onLabel = "Sí", offLabel = "No"
        )
        base.startsWith("fr") -> AppStrings(
            settings = "Paramètres", management = "Gestion", system = "Système", support = "Support",
            templateManagement = "Modèles", lookupManagement = "Recherches",
            tagManagement = "Étiquettes", lookupSearchEngine = "Moteur de recherche",
            replayTutorial = "Revoir le tutoriel", securityAndBackup = "Sécurité et sauvegarde",
            securityAndBackupSubtitle = "Verrouillage, sauvegardes chiffrées et export",
            appearance = "Apparence", appearanceSubtitle = "Thème et affichage",
            interfaceLanguage = "Langue de l'interface", recentlyDeleted = "Supprimés récemment",
            recentlyDeletedSubtitle = "Restaurer ou supprimer définitivement",
            getInTouch = "Nous contacter", helpUsImprove = "Aidez-nous à améliorer",
            securitySection = "SÉCURITÉ", appLock = "Verrouillage de l'app",
            screenSecurity = "Sécurité d'écran", libraryEncryption = "Chiffrement de la bibliothèque",
            encryptedBackupsSection = "SAUVEGARDES CHIFFRÉES", masterPassword = "Mot de passe principal",
            automaticBackups = "Sauvegardes automatiques", backupNow = "Sauvegarder", restore = "Restaurer",
            downloadYourData = "Télécharger vos données",
            downloadUnencryptedTitle = "TÉLÉCHARGER VOS DONNÉES (NON CHIFFRÉES)",
            downloadUnencryptedWarning = "Exporte votre bibliothèque en .zip non chiffré (Markdown et images). Contrairement aux sauvegardes, toute personne ayant ce fichier peut lire vos données.",
            downloadDataButton = "Télécharger ZIP non chiffré",
            searchLanguages = "Rechercher une langue...", systemDefault = "Par défaut du système",
            theme = "Thème", light = "Clair", dark = "Sombre", display = "Affichage",
            keepScreenAwake = "Garder l'écran allumé",
            back = "Retour", save = "Enregistrer", cancel = "Annuler", delete = "Supprimer", confirm = "Confirmer",
            onLabel = "Activé", offLabel = "Désactivé"
        )
        base.startsWith("de") -> AppStrings(
            settings = "Einstellungen", management = "Verwaltung", system = "System", support = "Hilfe",
            templateManagement = "Vorlagen", lookupManagement = "Nachschlagen",
            tagManagement = "Tags", lookupSearchEngine = "Suchmaschine",
            replayTutorial = "Tutorial wiederholen", securityAndBackup = "Sicherheit & Backup",
            securityAndBackupSubtitle = "App-Sperre, verschlüsselte Backups & Export",
            appearance = "Darstellung", appearanceSubtitle = "Design & Anzeige",
            interfaceLanguage = "Sprache", recentlyDeleted = "Zuletzt gelöscht",
            recentlyDeletedSubtitle = "Wiederherstellen oder endgültig löschen",
            getInTouch = "Kontakt", helpUsImprove = "App verbessern",
            securitySection = "SICHERHEIT", appLock = "App-Sperre",
            screenSecurity = "Bildschirmsicherheit", libraryEncryption = "Bibliotheksverschlüsselung",
            encryptedBackupsSection = "VERSCHLÜSSELTE BACKUPS", masterPassword = "Master-Passwort",
            automaticBackups = "Automatische Backups", backupNow = "Jetzt sichern", restore = "Wiederherstellen",
            downloadYourData = "Daten herunterladen",
            downloadUnencryptedTitle = "DATEN HERUNTERLADEN (UNVERSCHLÜSSELT)",
            downloadUnencryptedWarning = "Exportiert deine Bibliothek als unverschlüsselte .zip-Datei (Markdown & Bilder). Anders als Backups kann jeder mit dieser Datei deine Daten lesen.",
            downloadDataButton = "Unverschlüsseltes ZIP laden",
            searchLanguages = "Sprachen suchen...", systemDefault = "Systemstandard",
            theme = "Design", light = "Hell", dark = "Dunkel", display = "Anzeige",
            keepScreenAwake = "Bildschirm anlassen",
            back = "Zurück", save = "Speichern", cancel = "Abbrechen", delete = "Löschen", confirm = "Bestätigen",
            onLabel = "An", offLabel = "Aus"
        )
        base.startsWith("it") -> AppStrings(
            settings = "Impostazioni", management = "Gestione", system = "Sistema", support = "Supporto",
            templateManagement = "Modelli", lookupManagement = "Ricerche",
            tagManagement = "Tag", lookupSearchEngine = "Motore di ricerca",
            replayTutorial = "Ripeti tutorial", securityAndBackup = "Sicurezza e backup",
            securityAndBackupSubtitle = "Blocco app, backup cifrati ed esportazione",
            appearance = "Aspetto", appearanceSubtitle = "Tema e schermo",
            interfaceLanguage = "Lingua interfaccia", recentlyDeleted = "Eliminati di recente",
            getInTouch = "Contattaci", helpUsImprove = "Aiutaci a migliorare",
            securitySection = "SICUREZZA", appLock = "Blocco app",
            screenSecurity = "Sicurezza schermo", libraryEncryption = "Crittografia libreria",
            encryptedBackupsSection = "BACKUP CIFRATI", masterPassword = "Password principale",
            automaticBackups = "Backup automatici", backupNow = "Backup ora", restore = "Ripristina",
            downloadYourData = "Scarica i tuoi dati",
            downloadUnencryptedTitle = "SCARICA I TUOI DATI (NON CIFRATI)",
            downloadUnencryptedWarning = "Esporta la libreria come file .zip non cifrato (Markdown e immagini). A differenza dei backup, chiunque abbia questo file può leggere i tuoi dati.",
            downloadDataButton = "Scarica ZIP non cifrato",
            searchLanguages = "Cerca lingue...", systemDefault = "Predefinito di sistema",
            theme = "Tema", light = "Chiaro", dark = "Scuro", display = "Schermo",
            keepScreenAwake = "Mantieni schermo acceso",
            back = "Indietro", save = "Salva", cancel = "Annulla", delete = "Elimina", confirm = "Conferma"
        )
        base.startsWith("pt") -> AppStrings(
            settings = "Configurações", management = "Gerenciamento", system = "Sistema", support = "Suporte",
            templateManagement = "Modelos", lookupManagement = "Pesquisas",
            tagManagement = "Tags", lookupSearchEngine = "Mecanismo de busca",
            replayTutorial = "Rever tutorial", securityAndBackup = "Segurança e backup",
            securityAndBackupSubtitle = "Bloqueio, backups criptografados e exportação",
            appearance = "Aparência", appearanceSubtitle = "Tema e exibição",
            interfaceLanguage = "Idioma da interface", recentlyDeleted = "Excluídos recentemente",
            getInTouch = "Contato", helpUsImprove = "Ajude a melhorar",
            securitySection = "SEGURANÇA", appLock = "Bloqueio do app",
            screenSecurity = "Segurança de tela", libraryEncryption = "Criptografia da biblioteca",
            encryptedBackupsSection = "BACKUPS CRIPTOGRAFADOS", masterPassword = "Senha mestra",
            automaticBackups = "Backups automáticos", backupNow = "Fazer backup", restore = "Restaurar",
            downloadYourData = "Baixar seus dados",
            downloadUnencryptedTitle = "BAIXAR SEUS DADOS (SEM CRIPTOGRAFIA)",
            downloadUnencryptedWarning = "Exporta sua biblioteca como um arquivo .zip sem criptografia (Markdown e imagens). Diferente dos backups, qualquer pessoa com este arquivo pode ler seus dados.",
            downloadDataButton = "Baixar ZIP sem criptografia",
            searchLanguages = "Buscar idiomas...", systemDefault = "Padrão do sistema",
            theme = "Tema", light = "Claro", dark = "Escuro", display = "Tela",
            keepScreenAwake = "Manter tela ligada",
            back = "Voltar", save = "Salvar", cancel = "Cancelar", delete = "Excluir", confirm = "Confirmar"
        )
        base.startsWith("ru") -> AppStrings(
            settings = "Настройки", management = "Управление", system = "Система", support = "Поддержка",
            templateManagement = "Шаблоны", lookupManagement = "Поиски",
            tagManagement = "Теги", lookupSearchEngine = "Поисковая система",
            replayTutorial = "Повторить обучение", securityAndBackup = "Безопасность и резервное копирование",
            securityAndBackupSubtitle = "Блокировка, шифрованные копии и экспорт",
            appearance = "Оформление", appearanceSubtitle = "Тема и экран",
            interfaceLanguage = "Язык интерфейса", recentlyDeleted = "Недавно удалённые",
            getInTouch = "Связаться", helpUsImprove = "Помочь улучшить",
            securitySection = "БЕЗОПАСНОСТЬ", appLock = "Блокировка приложения",
            screenSecurity = "Защита экрана", libraryEncryption = "Шифрование библиотеки",
            encryptedBackupsSection = "ШИФРОВАННЫЕ КОПИИ", masterPassword = "Мастер-пароль",
            automaticBackups = "Автокопирование", backupNow = "Создать копию", restore = "Восстановить",
            downloadYourData = "Скачать данные",
            downloadUnencryptedTitle = "СКАЧАТЬ ДАННЫЕ (БЕЗ ШИФРОВАНИЯ)",
            downloadUnencryptedWarning = "Экспортирует библиотеку в обычный .zip файл без шифрования (Markdown и изображения). В отличие от резервных копий, любой с этим файлом сможет прочитать ваши данные.",
            downloadDataButton = "Скачать ZIP без шифрования",
            searchLanguages = "Поиск языков...", systemDefault = "По умолчанию системы",
            theme = "Тема", light = "Светлая", dark = "Тёмная", display = "Экран",
            keepScreenAwake = "Не выключать экран",
            back = "Назад", save = "Сохранить", cancel = "Отмена", delete = "Удалить", confirm = "Подтвердить"
        )
        base.startsWith("zh-tw") -> AppStrings(
            settings = "設定", management = "管理", system = "系統", support = "支援",
            templateManagement = "範本管理", lookupManagement = "查詢管理",
            tagManagement = "標籤管理", lookupSearchEngine = "搜尋引擎",
            replayTutorial = "重播教學", securityAndBackup = "安全性與備份",
            securityAndBackupSubtitle = "應用程式鎖、加密備份與資料匯出",
            appearance = "外觀", appearanceSubtitle = "主題與顯示",
            interfaceLanguage = "介面語言", recentlyDeleted = "最近刪除",
            getInTouch = "聯絡我們", helpUsImprove = "協助改進",
            securitySection = "安全性", appLock = "應用程式鎖",
            screenSecurity = "螢幕安全", libraryEncryption = "資料庫加密",
            encryptedBackupsSection = "加密備份", masterPassword = "主密碼",
            automaticBackups = "自動備份", backupNow = "立即備份", restore = "還原",
            downloadYourData = "下載你的資料",
            downloadUnencryptedTitle = "下載你的資料（未加密）",
            downloadUnencryptedWarning = "將資料庫匯出為未加密的 .zip 檔案（Markdown 與圖片）。與加密備份不同，任何取得此檔案的人都能讀取你的資料。",
            downloadDataButton = "下載未加密 ZIP",
            searchLanguages = "搜尋語言...", systemDefault = "跟隨系統",
            theme = "主題", light = "淺色", dark = "深色", display = "顯示",
            keepScreenAwake = "保持螢幕喚醒",
            back = "返回", save = "儲存", cancel = "取消", delete = "刪除", confirm = "確認"
        )
        base.startsWith("zh") -> AppStrings(
            settings = "设置", management = "管理", system = "系统", support = "支持",
            templateManagement = "模板管理", lookupManagement = "查询管理",
            tagManagement = "标签管理", lookupSearchEngine = "搜索引擎",
            replayTutorial = "重播教程", securityAndBackup = "安全与备份",
            securityAndBackupSubtitle = "应用锁、加密备份与数据导出",
            appearance = "外观", appearanceSubtitle = "主题与显示",
            interfaceLanguage = "界面语言", recentlyDeleted = "最近删除",
            getInTouch = "联系我们", helpUsImprove = "帮助改进",
            securitySection = "安全", appLock = "应用锁",
            screenSecurity = "屏幕安全", libraryEncryption = "资料库加密",
            encryptedBackupsSection = "加密备份", masterPassword = "主密码",
            automaticBackups = "自动备份", backupNow = "立即备份", restore = "恢复",
            downloadYourData = "下载你的数据",
            downloadUnencryptedTitle = "下载你的数据（未加密）",
            downloadUnencryptedWarning = "将资料库导出为未加密的 .zip 文件（Markdown 与图片）。与加密备份不同，任何获得此文件的人都可以读取你的数据。",
            downloadDataButton = "下载未加密 ZIP",
            searchLanguages = "搜索语言...", systemDefault = "跟随系统",
            theme = "主题", light = "浅色", dark = "深色", display = "显示",
            keepScreenAwake = "保持屏幕常亮",
            back = "返回", save = "保存", cancel = "取消", delete = "删除", confirm = "确认"
        )
        base.startsWith("ja") -> AppStrings(
            settings = "設定", management = "管理", system = "システム", support = "サポート",
            templateManagement = "テンプレート管理", lookupManagement = "検索履歴管理",
            tagManagement = "タグ管理", lookupSearchEngine = "検索エンジン",
            replayTutorial = "チュートリアルを再表示", securityAndBackup = "セキュリティとバックアップ",
            securityAndBackupSubtitle = "アプリロック・暗号化バックアップ・データ書き出し",
            appearance = "外観", appearanceSubtitle = "テーマと表示",
            interfaceLanguage = "表示言語", recentlyDeleted = "最近削除した項目",
            getInTouch = "お問い合わせ", helpUsImprove = "改善に協力する",
            securitySection = "セキュリティ", appLock = "アプリロック",
            screenSecurity = "画面セキュリティ", libraryEncryption = "ライブラリ暗号化",
            encryptedBackupsSection = "暗号化バックアップ", masterPassword = "マスターパスワード",
            automaticBackups = "自動バックアップ", backupNow = "今すぐバックアップ", restore = "復元",
            downloadYourData = "データをダウンロード",
            downloadUnencryptedTitle = "データをダウンロード（非暗号化）",
            downloadUnencryptedWarning = "ライブラリを暗号化なしの .zip ファイル（Markdownと画像）として書き出します。バックアップとは異なり、このファイルを持つ人は誰でも閲覧できます。",
            downloadDataButton = "非暗号化 ZIP をダウンロード",
            searchLanguages = "言語を検索...", systemDefault = "システム設定に従う",
            theme = "テーマ", light = "ライト", dark = "ダーク", display = "表示",
            keepScreenAwake = "画面をスリープさせない",
            back = "戻る", save = "保存", cancel = "キャンセル", delete = "削除", confirm = "確認"
        )
        base.startsWith("ko") -> AppStrings(
            settings = "설정", management = "관리", system = "시스템", support = "지원",
            templateManagement = "템플릿 관리", lookupManagement = "검색 관리",
            tagManagement = "태그 관리", lookupSearchEngine = "검색 엔진",
            replayTutorial = "튜토리얼 다시 보기", securityAndBackup = "보안 및 백업",
            securityAndBackupSubtitle = "앱 잠금, 암호화 백업 및 데이터 내보내기",
            appearance = "화면 스타일", appearanceSubtitle = "테마 및 디스플레이",
            interfaceLanguage = "인터페이스 언어", recentlyDeleted = "최근 삭제된 항목",
            getInTouch = "문의하기", helpUsImprove = "개선에 도움 주기",
            securitySection = "보안", appLock = "앱 잠금",
            screenSecurity = "화면 보안", libraryEncryption = "라이브러리 암호화",
            encryptedBackupsSection = "암호화된 백업", masterPassword = "마스터 비밀번호",
            automaticBackups = "자동 백업", backupNow = "지금 백업", restore = "복원",
            downloadYourData = "데이터 다운로드",
            downloadUnencryptedTitle = "데이터 다운로드 (암호화 안 됨)",
            downloadUnencryptedWarning = "라이브러리를 암호화되지 않은 .zip 파일(Markdown 및 이미지)로 내보냅니다. 암호화된 백업과 달리 이 파일이 있는 사람은 누구나 데이터를 읽을 수 있습니다.",
            downloadDataButton = "비암호화 ZIP 다운로드",
            searchLanguages = "언어 검색...", systemDefault = "시스템 기본값",
            theme = "테마", light = "라이트", dark = "다크", display = "디스플레이",
            keepScreenAwake = "화면 꺼짐 방지",
            back = "뒤로", save = "저장", cancel = "취소", delete = "삭제", confirm = "확인"
        )
        base.startsWith("hi") -> AppStrings(
            settings = "सेटिंग्स", management = "प्रबंधन", system = "सिस्टम", support = "सहायता",
            templateManagement = "टेम्पलेट प्रबंधन", lookupManagement = "लुकअप प्रबंधन",
            tagManagement = "टैग प्रबंधन", lookupSearchEngine = "सर्च इंजन",
            replayTutorial = "ट्यूटोरियल फिर से देखें", securityAndBackup = "सुरक्षा और बैकअप",
            securityAndBackupSubtitle = "ऐप लॉक, एन्क्रिप्टेड बैकअप और डेटा एक्सपोर्ट",
            appearance = "दिखावट", appearanceSubtitle = "थीम और डिस्प्ले",
            interfaceLanguage = "इंटरफ़ेस भाषा", recentlyDeleted = "हाल ही में हटाए गए",
            getInTouch = "संपर्क करें", helpUsImprove = "सुधारने में मदद करें",
            securitySection = "सुरक्षा", appLock = "ऐप लॉक",
            screenSecurity = "स्क्रीन सुरक्षा", libraryEncryption = "लाइब्रेरी एन्क्रिप्शन",
            encryptedBackupsSection = "एन्क्रिप्टेड बैकअप", masterPassword = "मास्टर पासवर्ड",
            automaticBackups = "ऑटोमैटिक बैकअप", backupNow = "अभी बैकअप लें", restore = "पुनर्स्थापित करें",
            downloadYourData = "अपना डेटा डाउनलोड करें",
            downloadUnencryptedTitle = "अपना डेटा डाउनलोड करें (बिना एन्क्रिप्शन)",
            downloadUnencryptedWarning = "आपकी लाइब्रेरी को बिना एन्क्रिप्शन वाली .zip फ़ाइल (Markdown और चित्र) के रूप में निर्यात करता है। बैकअप के विपरीत, यह फ़ाइल किसी के पास हो तो वह आपका डेटा पढ़ सकता है।",
            downloadDataButton = "बिना एन्क्रिप्शन ZIP डाउनलोड करें",
            searchLanguages = "भाषा खोजें...", systemDefault = "सिस्टम डिफ़ॉल्ट",
            theme = "थीम", light = "लाइट", dark = "डार्क", display = "डिस्प्ले",
            keepScreenAwake = "स्क्रीन चालू रखें",
            back = "वापस", save = "सहेजें", cancel = "रद्द करें", delete = "हटाएं", confirm = "पुष्टि करें"
        )
        base.startsWith("ur") -> AppStrings(
            settings = "ترتیبات", management = "انتظام", system = "سسٹم", support = "مدد",
            templateManagement = "ٹیمپلیٹ مینجمنٹ", lookupManagement = "لک اپ مینجمنٹ",
            tagManagement = "ٹیگ مینجمنٹ", lookupSearchEngine = "سرچ انجن",
            replayTutorial = "ٹیوٹوریل دوبارہ دیکھیں", securityAndBackup = "سیکیورٹی اور بیک اپ",
            securityAndBackupSubtitle = "ایپ لاک، خفیہ بیک اپ اور ڈیٹا ایکسپورٹ",
            appearance = "ظاہری شکل", appearanceSubtitle = "تھیم اور ڈسپلے",
            interfaceLanguage = "انٹرفیس کی زبان", recentlyDeleted = "حال ہی میں حذف شدہ",
            getInTouch = "رابطہ کریں", helpUsImprove = "بہتری میں مدد کریں",
            securitySection = "سیکیورٹی", appLock = "ایپ لاک",
            screenSecurity = "اسکرین سیکیورٹی", libraryEncryption = "لائبریری انکرپشن",
            encryptedBackupsSection = "انکرپٹڈ بیک اپ", masterPassword = "ماسٹر پاس ورڈ",
            automaticBackups = "خودکار بیک اپ", backupNow = "ابھی بیک اپ لیں", restore = "بحال کریں",
            downloadYourData = "اپنا ڈیٹا ڈاؤن لوڈ کریں",
            downloadUnencryptedTitle = "اپنا ڈیٹا ڈاؤن لوڈ کریں (بغیر انکرپشن)",
            downloadUnencryptedWarning = "آپ کی لائبریری کو بغیر انکرپشن کے سادہ .zip فائل (Markdown اور تصاویر) کے طور پر محفوظ کرتا ہے۔ بیک اپ کے برعکس، جس کے پاس یہ فائل ہو وہ آپ کا ڈیٹا پڑھ سکتا ہے۔",
            downloadDataButton = "بغیر انکرپشن ZIP ڈاؤن لوڈ کریں",
            searchLanguages = "زبان تلاش کریں...", systemDefault = "سسٹم ڈیفالٹ",
            theme = "تھیم", light = "روشن", dark = "تاریک", display = "ڈسپلے",
            keepScreenAwake = "اسکرین روشن رکھیں",
            back = "واپس", save = "محفوظ کریں", cancel = "منسوخ", delete = "حذف کریں", confirm = "تصدیق کریں"
        )
        base.startsWith("ar") -> AppStrings(
            settings = "الإعدادات", management = "الإدارة", system = "النظام", support = "الدعم",
            templateManagement = "إدارة القوالب", lookupManagement = "إدارة البحث",
            tagManagement = "إدارة الوسوم", lookupSearchEngine = "محرك البحث",
            replayTutorial = "إعادة الشرح", securityAndBackup = "الأمان والنسخ الاحتياطي",
            securityAndBackupSubtitle = "قفل التطبيق، النسخ المشفرة وتصدير البيانات",
            appearance = "المظهر", appearanceSubtitle = "السمة والعرض",
            interfaceLanguage = "لغة الواجهة", recentlyDeleted = "المحذوفة مؤخراً",
            getInTouch = "تواصل معنا", helpUsImprove = "ساعدنا على التحسين",
            securitySection = "الأمان", appLock = "قفل التطبيق",
            screenSecurity = "أمان الشاشة", libraryEncryption = "تشفير المكتبة",
            encryptedBackupsSection = "النسخ الاحتياطية المشفرة", masterPassword = "كلمة المرور الرئيسية",
            automaticBackups = "النسخ التلقائي", backupNow = "نسخ الآن", restore = "استعادة",
            downloadYourData = "تنزيل بياناتك",
            downloadUnencryptedTitle = "تنزيل بياناتك (غير مشفرة)",
            downloadUnencryptedWarning = "يصدّر مكتبتك كملف .zip عادي بدون تشفير (Markdown والصور). على عكس النسخ المشفرة، يمكن لأي شخص لديه هذا الملف قراءة بياناتك.",
            downloadDataButton = "تنزيل ZIP غير مشفر",
            searchLanguages = "البحث عن لغة...", systemDefault = "إعداد النظام الافتراضي",
            theme = "السمة", light = "فاتح", dark = "داكن", display = "العرض",
            keepScreenAwake = "إبقاء الشاشة مضاءة",
            back = "رجوع", save = "حفظ", cancel = "إلغاء", delete = "حذف", confirm = "تأكيد"
        )
        base.startsWith("fa") -> AppStrings(
            settings = "تنظیمات", management = "مدیریت", system = "سیستم", support = "پشتیبانی",
            securityAndBackup = "امنیت و پشتیبان‌گیری", appearance = "ظاهر",
            interfaceLanguage = "زبان رابط کاربری", recentlyDeleted = "موارد حذف‌شده اخیر",
            downloadYourData = "دانلود داده‌ها",
            downloadUnencryptedTitle = "دانلود داده‌ها (بدون رمزگذاری)",
            downloadUnencryptedWarning = "کتابخانه شما را به‌صورت فایل .zip ساده و بدون رمزگذاری ذخیره می‌کند. برخلاف نسخه‌های پشتیبان، هر کسی با این فایل می‌تواند داده‌های شما را بخواند.",
            searchLanguages = "جستجوی زبان...", systemDefault = "پیش‌فرض سیستم",
            back = "بازگشت", save = "ذخیره", cancel = "لغو", delete = "حذف", confirm = "تایید"
        )
        base.startsWith("he") -> AppStrings(
            settings = "הגדרות", management = "ניהול", system = "מערכת", support = "תמיכה",
            securityAndBackup = "אבטחה וגיבוי", appearance = "מראה",
            interfaceLanguage = "שפת ממשק", recentlyDeleted = "נמחקו לאחרונה",
            downloadYourData = "הורד את הנתונים שלך",
            downloadUnencryptedTitle = "הורד את הנתונים שלך (ללא הצפנה)",
            downloadUnencryptedWarning = "מייצא את הספרייה כקובץ .zip רגיל ללא הצפנה. בניגוד לגיבויים מוצפנים, כל מי שמחזיק בקובץ יכול לקרוא את הנתונים שלך.",
            searchLanguages = "חפש שפות...", systemDefault = "ברירת מחדל של המערכת",
            back = "חזרה", save = "שמור", cancel = "ביטול", delete = "מחק", confirm = "אשר"
        )
        base.startsWith("tr") -> AppStrings(
            settings = "Ayarlar", management = "Yönetim", system = "Sistem", support = "Destek",
            securityAndBackup = "Güvenlik ve Yedekleme", appearance = "Görünüm",
            interfaceLanguage = "Arayüz Dili", recentlyDeleted = "Son Silinenler",
            downloadYourData = "Verilerini indir",
            downloadUnencryptedTitle = "VERİLERİNİ İNDİR (ŞİFRESİZ)",
            downloadUnencryptedWarning = "Kütüphaneni şifresiz düz .zip dosyası olarak dışa aktarır. Yedeklemelerin aksine bu dosyaya sahip herkes verilerini okuyabilir.",
            searchLanguages = "Dil ara...", systemDefault = "Sistem Varsayılanı",
            back = "Geri", save = "Kaydet", cancel = "İptal", delete = "Sil", confirm = "Onayla"
        )
        base.startsWith("nl") -> AppStrings(
            settings = "Instellingen", management = "Beheer", system = "Systeem", support = "Ondersteuning",
            securityAndBackup = "Beveiliging & Back-up", appearance = "Uiterlijk",
            interfaceLanguage = "Taal", recentlyDeleted = "Recent verwijderd",
            downloadYourData = "Je gegevens downloaden",
            downloadUnencryptedTitle = "JE GEGEVENS DOWNLOADEN (ONVERSLEUTELD)",
            downloadUnencryptedWarning = "Exporteert je bibliotheek als een onversleuteld .zip-bestand. Anders dan back-ups kan iedereen met dit bestand je gegevens lezen.",
            searchLanguages = "Talen zoeken...", systemDefault = "Systeemstandaard",
            back = "Terug", save = "Opslaan", cancel = "Annuleren", delete = "Verwijderen", confirm = "Bevestigen"
        )
        base.startsWith("pl") -> AppStrings(
            settings = "Ustawienia", management = "Zarządzanie", system = "System", support = "Pomoc",
            securityAndBackup = "Bezpieczeństwo i kopia", appearance = "Wygląd",
            interfaceLanguage = "Język interfejsu", recentlyDeleted = "Ostatnio usunięte",
            downloadYourData = "Pobierz swoje dane",
            downloadUnencryptedTitle = "POBIERZ DANE (BEZ SZYFROWANIA)",
            downloadUnencryptedWarning = "Eksportuje bibliotekę jako nieszyfrowany plik .zip. W przeciwieństwie do kopii zapasowych, każdy posiadający ten plik może odczytać Twoje dane.",
            searchLanguages = "Szukaj języków...", systemDefault = "Domyślny systemowy",
            back = "Wstecz", save = "Zapisz", cancel = "Anuluj", delete = "Usuń", confirm = "Potwierdź"
        )
        base.startsWith("sv") -> AppStrings(
            settings = "Inställningar", management = "Hantering", system = "System", support = "Support",
            securityAndBackup = "Säkerhet & Backup", appearance = "Utseende",
            interfaceLanguage = "Gränssnittsspråk", recentlyDeleted = "Nyligen raderade",
            downloadYourData = "Ladda ner dina data",
            searchLanguages = "Sök språk...", systemDefault = "Systemstandard",
            back = "Tillbaka", save = "Spara", cancel = "Avbryt", delete = "Radera", confirm = "Bekräfta"
        )
        base.startsWith("id") -> AppStrings(
            settings = "Pengaturan", management = "Manajemen", system = "Sistem", support = "Dukungan",
            securityAndBackup = "Keamanan & Cadangan", appearance = "Tampilan",
            interfaceLanguage = "Bahasa Antarmuka", recentlyDeleted = "Baru Dihapus",
            downloadYourData = "Unduh data Anda",
            downloadUnencryptedTitle = "UNDUH DATA ANDA (TANPA ENKRIPSI)",
            downloadUnencryptedWarning = "Mengekspor pustaka sebagai file .zip biasa tanpa enkripsi. Berbeda dengan cadangan terenkripsi, siapa pun dengan file ini dapat membaca data Anda.",
            searchLanguages = "Cari bahasa...", systemDefault = "Default Sistem",
            back = "Kembali", save = "Simpan", cancel = "Batal", delete = "Hapus", confirm = "Konfirmasi"
        )
        base.startsWith("vi") -> AppStrings(
            settings = "Cài đặt", management = "Quản lý", system = "Hệ thống", support = "Hỗ trợ",
            securityAndBackup = "Bảo mật & Sao lưu", appearance = "Giao diện",
            interfaceLanguage = "Ngôn ngữ giao diện", recentlyDeleted = "Đã xóa gần đây",
            downloadYourData = "Tải xuống dữ liệu",
            searchLanguages = "Tìm ngôn ngữ...", systemDefault = "Mặc định hệ thống",
            back = "Quay lại", save = "Lưu", cancel = "Hủy", delete = "Xóa", confirm = "Xác nhận"
        )
        base.startsWith("th") -> AppStrings(
            settings = "การตั้งค่า", management = "การจัดการ", system = "ระบบ", support = "ช่วยเหลือ",
            securityAndBackup = "ความปลอดภัยและสำรองข้อมูล", appearance = "รูปลักษณ์",
            interfaceLanguage = "ภาษาอินเทอร์เฟซ", recentlyDeleted = "ที่ลบล่าสุด",
            downloadYourData = "ดาวน์โหลดข้อมูลของคุณ",
            searchLanguages = "ค้นหาภาษา...", systemDefault = "ค่าเริ่มต้นของระบบ",
            back = "ย้อนกลับ", save = "บันทึก", cancel = "ยกเลิก", delete = "ลบ", confirm = "ยืนยัน"
        )
        base.startsWith("bn") -> AppStrings(
            settings = "সেটিংস", management = "ব্যবস্থাপনা", system = "সিস্টেম", support = "সহায়তা",
            securityAndBackup = "নিরাপত্তা ও ব্যাকআপ", appearance = "চেহারা",
            interfaceLanguage = "ইন্টারফেসের ভাষা", recentlyDeleted = "সম্প্রতি মুছে ফেলা",
            downloadYourData = "আপনার ডেটা ডাউনলোড করুন",
            searchLanguages = "ভাষা খুঁজুন...", systemDefault = "সিস্টেম ডিফল্ট",
            back = "ফিরে যান", save = "সংরক্ষণ", cancel = "বাতিল", delete = "মুছুন", confirm = "নিশ্চিত করুন"
        )
        base.startsWith("ta") -> AppStrings(
            settings = "அமைப்புகள்", management = "மேலாண்மை", system = "கணினி", support = "ஆதரவு",
            securityAndBackup = "பாதுகாப்பு & காப்புப்பிரதி", appearance = "தோற்றம்",
            interfaceLanguage = "இடைமுக மொழி", recentlyDeleted = "சமீபத்தில் நீக்கியவை",
            downloadYourData = "உங்கள் தரவைப் பதிவிறக்கவும்",
            searchLanguages = "மொழிகளைத் தேடு...", systemDefault = "கணினி இயல்புநிலை",
            back = "பின்", save = "சேமி", cancel = "ரத்து", delete = "நீக்கு", confirm = "உறுதிசெய்"
        )
        base.startsWith("uk") -> AppStrings(
            settings = "Налаштування", management = "Керування", system = "Система", support = "Підтримка",
            securityAndBackup = "Безпека та копії", appearance = "Вигляд",
            interfaceLanguage = "Мова інтерфейсу", recentlyDeleted = "Нещодавно видалені",
            downloadYourData = "Завантажити дані",
            searchLanguages = "Пошук мов...", systemDefault = "Системна за замовчуванням",
            back = "Назад", save = "Зберегти", cancel = "Скасувати", delete = "Видалити", confirm = "Підтвердити"
        )
        base.startsWith("el") -> AppStrings(
            settings = "Ρυθμίσεις", management = "Διαχείριση", system = "Σύστημα", support = "Υποστήριξη",
            securityAndBackup = "Ασφάλεια & Αντίγραφα", appearance = "Εμφάνιση",
            interfaceLanguage = "Γλώσσα διεπαφής", recentlyDeleted = "Πρόσφατα διαγραμμένα",
            downloadYourData = "Λήψη δεδομένων",
            searchLanguages = "Αναζήτηση γλωσσών...", systemDefault = "Προεπιλογή συστήματος",
            back = "Πίσω", save = "Αποθήκευση", cancel = "Ακύρωση", delete = "Διαγραφή", confirm = "Επιβεβαίωση"
        )
        base.startsWith("cs") -> AppStrings(
            settings = "Nastavení", management = "Správa", system = "Systém", support = "Podpora",
            securityAndBackup = "Zabezpečení a zálohy", appearance = "Vzhled",
            interfaceLanguage = "Jazyk rozhraní", recentlyDeleted = "Nedávno smazané",
            downloadYourData = "Stáhnout svá data",
            searchLanguages = "Hledat jazyky...", systemDefault = "Výchozí systému",
            back = "Zpět", save = "Uložit", cancel = "Zrušit", delete = "Smazat", confirm = "Potvrdit"
        )
        base.startsWith("ro") -> AppStrings(
            settings = "Setări", management = "Administrare", system = "Sistem", support = "Suport",
            securityAndBackup = "Securitate și backup", appearance = "Aspect",
            interfaceLanguage = "Limba interfeței", recentlyDeleted = "Șterse recent",
            downloadYourData = "Descarcă datele",
            searchLanguages = "Caută limbi...", systemDefault = "Implicit sistem",
            back = "Înapoi", save = "Salvează", cancel = "Anulează", delete = "Șterge", confirm = "Confirmă"
        )
        base.startsWith("ms") -> AppStrings(
            settings = "Tetapan", management = "Pengurusan", system = "Sistem", support = "Sokongan",
            securityAndBackup = "Keselamatan & Sandaran", appearance = "Penampilan",
            interfaceLanguage = "Bahasa Antara Muka", recentlyDeleted = "Baru Dipadam",
            downloadYourData = "Muat turun data anda",
            searchLanguages = "Cari bahasa...", systemDefault = "Lalai Sistem",
            back = "Kembali", save = "Simpan", cancel = "Batal", delete = "Padam", confirm = "Sahkan"
        )
        else -> englishStrings
    }
}
