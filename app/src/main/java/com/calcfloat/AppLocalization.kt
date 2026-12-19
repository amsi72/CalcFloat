package com.calcfloat

import android.content.Context
import androidx.compose.runtime.Immutable

enum class AppLanguage(val code: String, val nativeName: String) {
    PT("pt", "Português"),
    EN("en", "English"),
    ES("es", "Español");

    companion object {
        fun fromCode(code: String?): AppLanguage {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: PT
        }
    }
}

@Immutable
data class AppStrings(
    val menuOptions: String,
    val menuColors: String,
    val menuLanguage: String,
    val menuContribute: String,
    val menuAbout: String,
    val changeLanguageTitle: String,
    val minimize: String,
    val close: String,
    val backToCalculator: String,
    val expandMax: String,
    val restoreWindow: String,
    val copyResult: String,
    val clearHistory: String,
    val paperTapeButtonDesc: String,
    val paperTapeTitle: String,
    val paperTapeCopiedLabel: String,
    val paperTapeEmpty: String,
    val paperTapeTotalLabel: String,
    val backspace: String,
    val divisionByZero: String,
    val errorLabel: String,
    val colorsTitle: String,
    val windowBackground: String,
    val displayLabel: String,
    val numericKeys: String,
    val functionKeys: String,
    val operatorKeys: String,
    val equalsKey: String,
    val contributeTitle: String,
    val contributePrompt: String,
    val mercadoPagoLabel: String,
    val mercadoPagoAction: String,
    val pixLabel: String,
    val pixKeyLabel: String,
    val pixCopyAction: String,
    val pixCopiedFeedback: String,
    val aboutTitle: String,
    val appLogoDesc: String,
    val versionPrefix: String,
    val githubLabel: String,
    val sendFeedbackLabel: String,
    val privacyPolicyLabel: String,
    val autoCheckLabel: String,
    val checkUpdateLabel: String,
    val checkingUpdatesLabel: String,
    val downloadingUpdateFormat: String,
    val newVersionFormat: String,
    val updateAction: String,
    val ignoreAction: String,
    val updateAvailableFeedbackFormat: String,
    val upToDateFeedbackFormat: String,
    val updateCheckError: String,
    val downloadingFeedbackFormat: String,
    val installerStartedFormat: String,
    val unknownSourcesPermissionRequired: String,
    val installerOpenError: String,
    val downloadFailedError: String,
    val installingUpdateFormat: String,
    val confirmUpdatePrompt: String,
    val updateInstalledSuccess: String,
    val updateInstallCancelled: String,
    val invalidUpdatePackageError: String,
    val updateStorageError: String,
    val updateConflictError: String,
    val versionHistoryTitle: String,
    val loadingVersionHistory: String,
    val madeWithLoveForCommunityBy: String,
    val allRightsReserved: String,
    val feedbackEmailSubjectFormat: String,
    val feedbackChooserTitle: String,
    val mainSubtitle: String,
    val permissionGrantedTitle: String,
    val permissionPendingTitle: String,
    val permissionGrant: String,
    val permissionGrantAction: String,
    val permissionGrantedText: String,
    val permissionPendingText: String,
    val openCalculator: String,
    val closeCalculator: String,
    val tileCardTitle: String,
    val tileCardTextModern: String,
    val tileCardTextLegacy: String,
    val tileAdd: String,
    val tileAdded: String,
    val tileAlreadyAdded: String,
    val tileNotAdded: String
)

object AppLocalization {
    private const val PREFS_NAME = "calcfloat_prefs"
    private const val KEY_LANGUAGE = "app_language"

    const val MERCADO_PAGO_URL = "https://link.mercadopago.com.br/calcfloat"
    const val PIX_KEY = "a21d6cf3-78a3-4f8c-9244-1500319cc4fa"

    fun loadLanguage(context: Context): AppLanguage {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, AppLanguage.PT.code))
    }

    fun saveLanguage(context: Context, language: AppLanguage) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, language.code)
            .apply()
    }

    fun presetName(presetId: String, fallback: String, language: AppLanguage): String {
        return when (language) {
            AppLanguage.PT -> fallback
            AppLanguage.EN -> when (presetId) {
                "saturno_orbita" -> "Saturn Orbit"
                "grafite" -> "Graphite"
                "amoled" -> "AMOLED"
                "claro" -> "Light"
                "esmeralda" -> "Emerald"
                "ambar" -> "Amber"
                else -> fallback
            }
            AppLanguage.ES -> when (presetId) {
                "saturno_orbita" -> "Órbita de Saturno"
                "grafite" -> "Grafito"
                "amoled" -> "AMOLED"
                "claro" -> "Claro"
                "esmeralda" -> "Esmeralda"
                "ambar" -> "Ámbar"
                else -> fallback
            }
        }
    }

    fun privacyPolicyUrl(language: AppLanguage): String {
        return when (language) {
            AppLanguage.PT -> "https://github.com/amsi72/CalcFloat/blob/main/PRIVACY.md"
            AppLanguage.EN -> "https://github.com/amsi72/CalcFloat/blob/main/PRIVACY_EN.md"
            AppLanguage.ES -> "https://github.com/amsi72/CalcFloat/blob/main/PRIVACY_ES.md"
        }
    }

    fun strings(language: AppLanguage): AppStrings = when (language) {
        AppLanguage.PT -> AppStrings(
            menuOptions = "Opções",
            menuColors = "Cores",
            menuLanguage = "Alterar idioma",
            menuContribute = "Contribuir",
            menuAbout = "Sobre",
            changeLanguageTitle = "Alterar idioma",
            minimize = "Minimizar",
            close = "Fechar",
            backToCalculator = "Voltar para a calculadora",
            expandMax = "Expandir ao máximo",
            restoreWindow = "Restaurar tamanho e posição",
            copyResult = "Copiar resultado",
            clearHistory = "Limpar histórico",
            paperTapeButtonDesc = "Lista de cálculos",
            paperTapeTitle = "COPIAR",
            paperTapeCopiedLabel = "COPIADO",
            paperTapeEmpty = "Nenhum cálculo registrado.",
            paperTapeTotalLabel = "TOTAL",
            backspace = "Apagar",
            divisionByZero = "Divisão por zero",
            errorLabel = "Erro",
            colorsTitle = "Cores",
            windowBackground = "Fundo da janela",
            displayLabel = "Display (visor)",
            numericKeys = "Teclas numéricas (0–9)",
            functionKeys = "Teclas de função (C, ⌫, %)",
            operatorKeys = "Operadores (+, −, ×, ÷)",
            equalsKey = "Tecla igual (=)",
            contributeTitle = "Contribuir",
            contributePrompt = "Se o CalcFloat ajuda no seu dia a dia, apoie o projeto. Use Mercado Pago ou Pix.",
            mercadoPagoLabel = "Mercado Pago",
            mercadoPagoAction = "Abrir Mercado Pago",
            pixLabel = "Pix",
            pixKeyLabel = "Chave Pix (aleatória)",
            pixCopyAction = "Copiar chave Pix",
            pixCopiedFeedback = "Chave Pix copiada.",
            aboutTitle = "Sobre",
            appLogoDesc = "Logo do CalcFloat",
            versionPrefix = "Versão",
            githubLabel = "GitHub",
            sendFeedbackLabel = "Enviar sugestão ou erro",
            privacyPolicyLabel = "Política de privacidade",
            autoCheckLabel = "Verificação automática",
            checkUpdateLabel = "Verificar atualização",
            checkingUpdatesLabel = "Verificando atualizações...",
            downloadingUpdateFormat = "Baixando atualização (%d%%)...",
            newVersionFormat = "Nova versão v%s",
            updateAction = "Atualizar",
            ignoreAction = "Ignorar",
            updateAvailableFeedbackFormat = "Nova versão v%s disponível!",
            upToDateFeedbackFormat = "Você já está na versão mais recente (v%s).",
            updateCheckError = "Sem conexão ou falha ao verificar atualizações.",
            downloadingFeedbackFormat = "Baixando v%s...",
            installerStartedFormat = "Instalador iniciado para v%s.",
            unknownSourcesPermissionRequired = "Permita instalar apps desconhecidos e toque em Atualizar novamente.",
            installerOpenError = "Não foi possível concluir a instalação interna da atualização.",
            downloadFailedError = "Falha ao baixar atualização.",
            installingUpdateFormat = "Instalando v%s...",
            confirmUpdatePrompt = "Confirme a atualização do CalcFloat na janela do sistema.",
            updateInstalledSuccess = "Atualização instalada com sucesso.",
            updateInstallCancelled = "Atualização cancelada.",
            invalidUpdatePackageError = "Pacote de atualização inválido ou incompatível com o CalcFloat.",
            updateStorageError = "Espaço insuficiente no dispositivo para instalar a atualização.",
            updateConflictError = "Conflito de assinatura ou versão incompatível com o aplicativo instalado.",
            versionHistoryTitle = "Histórico de Versões",
            loadingVersionHistory = "Carregando histórico do GitHub...",
            madeWithLoveForCommunityBy = "Feito com ❤️ para a comunidade por",
            allRightsReserved = "Todos os direitos reservados.",
            feedbackEmailSubjectFormat = "CalcFloat v%s - Sugestão / Erro",
            feedbackChooserTitle = "Enviar sugestão ou erro",
            mainSubtitle = "Calculadora flutuante redimensionável para uso rápido sobre qualquer aplicativo.",
            permissionGrantedTitle = "Permissão de sobreposição ativa",
            permissionPendingTitle = "Permissão de sobreposição pendente",
            permissionGrant = "Permitir",
            permissionGrantAction = "Conceder permissão",
            permissionGrantedText = "Pronto para abrir a calculadora flutuante sobre outros aplicativos.",
            permissionPendingText = "Autorize \"Exibir sobre outros apps\" para usar a calculadora flutuante.",
            openCalculator = "Abrir calculadora flutuante",
            closeCalculator = "Fechar calculadora flutuante",
            tileCardTitle = "Atalho nas Configurações Rápidas",
            tileCardTextModern = "Adicione o bloco do CalcFloat ao painel rápido para abrir ou fechar de qualquer tela.",
            tileCardTextLegacy = "Abra as Configurações Rápidas do sistema e arraste o bloco CalcFloat para os atalhos ativos.",
            tileAdd = "Adicionar bloco",
            tileAdded = "Bloco adicionado às Configurações Rápidas.",
            tileAlreadyAdded = "O bloco já está nas Configurações Rápidas.",
            tileNotAdded = "Não foi possível adicionar o bloco agora."
        )

        AppLanguage.EN -> AppStrings(
            menuOptions = "Options",
            menuColors = "Colors",
            menuLanguage = "Change language",
            menuContribute = "Contribute",
            menuAbout = "About",
            changeLanguageTitle = "Change language",
            minimize = "Minimize",
            close = "Close",
            backToCalculator = "Back to calculator",
            expandMax = "Expand to maximum",
            restoreWindow = "Restore size and position",
            copyResult = "Copy result",
            clearHistory = "Clear history",
            paperTapeButtonDesc = "Calculation list",
            paperTapeTitle = "COPY",
            paperTapeCopiedLabel = "COPIED",
            paperTapeEmpty = "No calculations recorded.",
            paperTapeTotalLabel = "TOTAL",
            backspace = "Backspace",
            divisionByZero = "Division by zero",
            errorLabel = "Error",
            colorsTitle = "Colors",
            windowBackground = "Window background",
            displayLabel = "Display",
            numericKeys = "Number keys (0–9)",
            functionKeys = "Function keys (C, ⌫, %)",
            operatorKeys = "Operators (+, −, ×, ÷)",
            equalsKey = "Equals key (=)",
            contributeTitle = "Contribute",
            contributePrompt = "If CalcFloat helps your day-to-day work, support the project. Use Mercado Pago or Pix.",
            mercadoPagoLabel = "Mercado Pago",
            mercadoPagoAction = "Open Mercado Pago",
            pixLabel = "Pix",
            pixKeyLabel = "Pix key (random)",
            pixCopyAction = "Copy Pix key",
            pixCopiedFeedback = "Pix key copied.",
            aboutTitle = "About",
            appLogoDesc = "CalcFloat logo",
            versionPrefix = "Version",
            githubLabel = "GitHub",
            sendFeedbackLabel = "Send feedback or bug report",
            privacyPolicyLabel = "Privacy policy",
            autoCheckLabel = "Automatic check",
            checkUpdateLabel = "Check for updates",
            checkingUpdatesLabel = "Checking for updates...",
            downloadingUpdateFormat = "Downloading update (%d%%)...",
            newVersionFormat = "New version v%s",
            updateAction = "Update",
            ignoreAction = "Ignore",
            updateAvailableFeedbackFormat = "New version v%s available!",
            upToDateFeedbackFormat = "You are already on the latest version (v%s).",
            updateCheckError = "No connection or failed to check for updates.",
            downloadingFeedbackFormat = "Downloading v%s...",
            installerStartedFormat = "Installer started for v%s.",
            unknownSourcesPermissionRequired = "Allow installing unknown apps and tap Update again.",
            installerOpenError = "Could not complete the in-app update installation.",
            downloadFailedError = "Failed to download update.",
            installingUpdateFormat = "Installing v%s...",
            confirmUpdatePrompt = "Confirm the CalcFloat update on the system prompt.",
            updateInstalledSuccess = "Update installed successfully.",
            updateInstallCancelled = "Update cancelled.",
            invalidUpdatePackageError = "Invalid update package or incompatible with CalcFloat.",
            updateStorageError = "Not enough storage space to install the update.",
            updateConflictError = "Signature conflict or version incompatible with the installed app.",
            versionHistoryTitle = "Version History",
            loadingVersionHistory = "Loading history from GitHub...",
            madeWithLoveForCommunityBy = "Made with ❤️ for the community by",
            allRightsReserved = "All rights reserved.",
            feedbackEmailSubjectFormat = "CalcFloat v%s - Suggestion / Bug",
            feedbackChooserTitle = "Send feedback or bug report",
            mainSubtitle = "Resizable floating calculator for quick math over any app.",
            permissionGrantedTitle = "Overlay permission active",
            permissionPendingTitle = "Overlay permission required",
            permissionGrant = "Allow",
            permissionGrantAction = "Grant permission",
            permissionGrantedText = "Ready to open the floating calculator over other apps.",
            permissionPendingText = "Allow \"Display over other apps\" to use the floating calculator.",
            openCalculator = "Open floating calculator",
            closeCalculator = "Close floating calculator",
            tileCardTitle = "Quick Settings Tile",
            tileCardTextModern = "Add the CalcFloat tile to Quick Settings to toggle it from any screen.",
            tileCardTextLegacy = "Open system Quick Settings and drag the CalcFloat tile into active shortcuts.",
            tileAdd = "Add tile",
            tileAdded = "Tile added to Quick Settings.",
            tileAlreadyAdded = "Tile is already in Quick Settings.",
            tileNotAdded = "Could not add the tile right now."
        )

        AppLanguage.ES -> AppStrings(
            menuOptions = "Opciones",
            menuColors = "Colores",
            menuLanguage = "Cambiar idioma",
            menuContribute = "Contribuir",
            menuAbout = "Acerca de",
            changeLanguageTitle = "Cambiar idioma",
            minimize = "Minimizar",
            close = "Cerrar",
            backToCalculator = "Volver a la calculadora",
            expandMax = "Expandir al máximo",
            restoreWindow = "Restaurar tamaño y posición",
            copyResult = "Copiar resultado",
            clearHistory = "Limpiar historial",
            paperTapeButtonDesc = "Lista de cálculos",
            paperTapeTitle = "COPIAR",
            paperTapeCopiedLabel = "COPIADO",
            paperTapeEmpty = "No hay cálculos registrados.",
            paperTapeTotalLabel = "TOTAL",
            backspace = "Borrar",
            divisionByZero = "División por cero",
            errorLabel = "Error",
            colorsTitle = "Colores",
            windowBackground = "Fondo de la ventana",
            displayLabel = "Pantalla (visor)",
            numericKeys = "Teclas numéricas (0–9)",
            functionKeys = "Teclas de función (C, ⌫, %)",
            operatorKeys = "Operadores (+, −, ×, ÷)",
            equalsKey = "Tecla igual (=)",
            contributeTitle = "Contribuir",
            contributePrompt = "Si CalcFloat te ayuda en el día a día, apoya el proyecto. Usa Mercado Pago o Pix.",
            mercadoPagoLabel = "Mercado Pago",
            mercadoPagoAction = "Abrir Mercado Pago",
            pixLabel = "Pix",
            pixKeyLabel = "Clave Pix (aleatoria)",
            pixCopyAction = "Copiar clave Pix",
            pixCopiedFeedback = "Clave Pix copiada.",
            aboutTitle = "Acerca de",
            appLogoDesc = "Logotipo de CalcFloat",
            versionPrefix = "Versión",
            githubLabel = "GitHub",
            sendFeedbackLabel = "Enviar sugerencia o error",
            privacyPolicyLabel = "Política de privacidad",
            autoCheckLabel = "Verificación automática",
            checkUpdateLabel = "Buscar actualización",
            checkingUpdatesLabel = "Buscando actualizaciones...",
            downloadingUpdateFormat = "Descargando actualización (%d%%)...",
            newVersionFormat = "Nueva versión v%s",
            updateAction = "Actualizar",
            ignoreAction = "Ignorar",
            updateAvailableFeedbackFormat = "¡Nueva versión v%s disponible!",
            upToDateFeedbackFormat = "Ya tienes la versión más reciente (v%s).",
            updateCheckError = "Sin conexión o error al buscar actualizaciones.",
            downloadingFeedbackFormat = "Descargando v%s...",
            installerStartedFormat = "Instalador iniciado para v%s.",
            unknownSourcesPermissionRequired = "Permite instalar apps desconocidas y toca Actualizar de nuevo.",
            installerOpenError = "No se pudo completar la instalación interna de la actualización.",
            downloadFailedError = "Error al descargar la actualización.",
            installingUpdateFormat = "Instalando v%s...",
            confirmUpdatePrompt = "Confirma la actualización de CalcFloat en la ventana del sistema.",
            updateInstalledSuccess = "Actualización instalada con éxito.",
            updateInstallCancelled = "Actualización cancelada.",
            invalidUpdatePackageError = "Paquete de actualización inválido o incompatible con CalcFloat.",
            updateStorageError = "Espacio insuficiente en el dispositivo para instalar la actualización.",
            updateConflictError = "Conflicto de firma o versión incompatible con la aplicación instalada.",
            versionHistoryTitle = "Historial de Versiones",
            loadingVersionHistory = "Cargando historial desde GitHub...",
            madeWithLoveForCommunityBy = "Hecho con ❤️ para la comunidad por",
            allRightsReserved = "Todos los derechos reservados.",
            feedbackEmailSubjectFormat = "CalcFloat v%s - Sugerencia / Error",
            feedbackChooserTitle = "Enviar sugerencia o error",
            mainSubtitle = "Calculadora flotante redimensionable para cálculos rápidos sobre cualquier aplicación.",
            permissionGrantedTitle = "Permiso de superposición activo",
            permissionPendingTitle = "Permiso de superposición pendiente",
            permissionGrant = "Permitir",
            permissionGrantAction = "Conceder permiso",
            permissionGrantedText = "Listo para abrir la calculadora flotante sobre otras aplicaciones.",
            permissionPendingText = "Autoriza \"Mostrar sobre otras apps\" para usar la calculadora flotante.",
            openCalculator = "Abrir calculadora flutuante",
            closeCalculator = "Cerrar calculadora flutuante",
            tileCardTitle = "Acceso en Ajustes Rápidos",
            tileCardTextModern = "Añade el mosaico de CalcFloat al panel rápido para abrir o cerrar desde cualquier pantalla.",
            tileCardTextLegacy = "Abre los Ajustes Rápidos del sistema y arrastra el mosaico CalcFloat a los accesos activos.",
            tileAdd = "Añadir mosaico",
            tileAdded = "Mosaico añadido a Ajustes Rápidos.",
            tileAlreadyAdded = "El mosaico ya está en Ajustes Rápidos.",
            tileNotAdded = "No se pudo añadir el mosaico ahora."
        )
    }
}
