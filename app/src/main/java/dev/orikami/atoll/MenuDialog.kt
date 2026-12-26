package dev.orikami.atoll

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.text.InputType
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * Menu de l'interface commune : panneau sombre arrondi, lignes en pastilles, la ligne
 * sélectionnée remplie de la couleur d'accent. Pilotable à la télécommande.
 */
class MenuDialog(private val ctx: Context, title: CharSequence, private val widthDp: Float = WIDTH_DP) {

    /** Le panneau du menu, indépendant de la fenêtre qui le porte. */
    val panel = ScrollView(ctx)
    val dialog: Dialog by lazy {
        Dialog(ctx, android.R.style.Theme_DeviceDefault_Dialog_NoActionBar).apply {
            setContentView(panel)
            window?.apply {
                setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                setDimAmount(0.7f)
                setLayout(Ui.dp(ctx, widthDp), WRAP_CONTENT)
            }
        }
    }
    private val column = LinearLayout(ctx)
    private var first: View? = null

    init {
        val pad = Ui.dp(ctx, 18f)
        column.orientation = LinearLayout.VERTICAL
        column.setPadding(pad, pad, pad, Ui.dp(ctx, 10f))

        val heading = Ui.text(ctx, 20f, 700, Ui.LABEL)
        heading.text = title
        heading.maxLines = 2
        heading.setPadding(Ui.dp(ctx, 6f), Ui.dp(ctx, 2f), Ui.dp(ctx, 6f), Ui.dp(ctx, 14f))
        column.addView(heading, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))

        panel.isVerticalScrollBarEnabled = false
        panel.overScrollMode = View.OVER_SCROLL_NEVER
        panel.background = Ui.shape(Ui.alpha(Ui.CARD, 0xFA), Ui.dpf(ctx, 26f), Ui.dp(ctx, 1f), Ui.SEPARATOR)
        panel.clipToOutline = true
        panel.addView(column, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    }

    /** Paragraphe non sélectionnable. */
    fun text(message: CharSequence): MenuDialog {
        val v = Ui.text(ctx, 13.5f, 400, Ui.SECONDARY)
        v.text = message
        v.maxLines = 12
        v.setLineSpacing(Ui.dpf(ctx, 4f), 1f)
        v.setPadding(Ui.dp(ctx, 6f), 0, Ui.dp(ctx, 6f), Ui.dp(ctx, 14f))
        column.addView(v, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        return this
    }

    /** Contenu libre (le détail de la météo, par exemple), non sélectionnable. */
    fun view(content: View): MenuDialog {
        column.addView(content, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        return this
    }

    /** Champ de saisie d'une ligne. [onSubmit] reçoit le texte quand le clavier valide. */
    fun input(hint: CharSequence, onSubmit: (String) -> Unit): EditText {
        val v = EditText(ctx)
        val radius = Ui.dpf(ctx, ROW_DP / 2f)
        val normal = Ui.shape(Ui.FILL, radius, Ui.dp(ctx, 1f), Ui.SEPARATOR)
        val focused = Ui.shape(Ui.FILL, radius, Ui.dp(ctx, 2f), Ui.accent)
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        v.typeface = Ui.font(ctx, 600)
        v.setTextColor(Ui.LABEL)
        v.setHintTextColor(Ui.SECONDARY)
        v.hint = hint
        v.isSingleLine = true
        v.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        v.imeOptions = EditorInfo.IME_ACTION_SEARCH or EditorInfo.IME_FLAG_NO_EXTRACT_UI
        v.gravity = Gravity.CENTER_VERTICAL
        v.setPadding(Ui.dp(ctx, 18f), 0, Ui.dp(ctx, 18f), 0)
        v.background = normal
        Ui.plainFocus(v)
        v.setOnFocusChangeListener { _, hasFocus -> v.background = if (hasFocus) focused else normal }
        v.setOnEditorActionListener { _, actionId, event ->
            val enter = event != null && event.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_UP
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE || enter) {
                onSubmit(v.text.toString())
                true
            } else {
                false
            }
        }
        column.addView(v, LinearLayout.LayoutParams(MATCH_PARENT, Ui.dp(ctx, ROW_DP)).apply { bottomMargin = Ui.dp(ctx, 8f) })
        if (first == null) first = v
        return v
    }

    /** Ligne sélectionnable. Avec [keepOpen], le menu reste ouvert après le clic. [sample] : échantillon de couleur à gauche. */
    fun item(label: CharSequence, keepOpen: Boolean = false, sample: Drawable? = null, action: (TextView) -> Unit): MenuDialog {
        val v = Ui.text(ctx, 15f, 600, Ui.LABEL)
        if (sample != null) {
            sample.setBounds(0, 0, Ui.dp(ctx, 46f), Ui.dp(ctx, 26f))
            v.setCompoundDrawablesRelative(sample, null, null, null)
            v.compoundDrawablePadding = Ui.dp(ctx, 14f)
        }
        val radius = Ui.dpf(ctx, ROW_DP / 2f)
        val normal = Ui.shape(Ui.FILL, radius)
        val focused = Ui.shape(Ui.accent, radius, Ui.dp(ctx, 2f), Ui.WHITE)
        v.text = label
        v.ellipsize = TextUtils.TruncateAt.END
        v.gravity = Gravity.CENTER_VERTICAL
        v.setPadding(Ui.dp(ctx, 18f), 0, Ui.dp(ctx, 18f), 0)
        v.background = normal
        v.isFocusable = true
        v.isClickable = true
        Ui.plainFocus(v)
        v.setOnFocusChangeListener { _, hasFocus -> lit(v, hasFocus, normal, focused) }
        v.setOnClickListener {
            if (!keepOpen) dialog.dismiss()
            action(v)
        }
        column.addView(v, LinearLayout.LayoutParams(MATCH_PARENT, Ui.dp(ctx, ROW_DP)).apply { bottomMargin = Ui.dp(ctx, 8f) })
        if (first == null) first = v
        return this
    }

    private fun lit(row: TextView, on: Boolean, normal: Drawable, focused: Drawable) {
        row.background = if (on) focused else normal
        row.setTextColor(if (on) Ui.onAccent else Ui.LABEL)
    }

    /** Pour les aperçus de test : dessine la première ligne comme sélectionnée. */
    fun previewFirstLit() {
        val row = first as? TextView ?: return
        if (row is EditText) return
        val radius = Ui.dpf(ctx, ROW_DP / 2f)
        lit(row, true, Ui.shape(Ui.FILL, radius), Ui.shape(Ui.accent, radius, Ui.dp(ctx, 2f), Ui.WHITE))
    }

    fun show(): Dialog {
        dialog.show()
        first?.requestFocus()
        return dialog
    }

    companion object {
        private const val ROW_DP = 44f
        const val WIDTH_DP = 340f
    }
}
