package com.temoogin.nadi

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView

/**
 * The app's own dialog box: the cream paper, the gold hairline, the app's face and
 * one green action. A plain AlertDialog comes out as a white Material panel with a
 * grey button, which is what he pointed at; this replaces it everywhere the app has
 * something to say.
 */
object AppDialog {

    fun show(
        context: Context,
        title: String?,
        body: String,
        action: String,
        onAction: (() -> Unit)? = null
    ): AlertDialog {
        val view = LayoutInflater.from(context).inflate(R.layout.view_app_dialog, null, false)
        val titleView = view.findViewById<TextView>(R.id.dialogTitle)
        if (title.isNullOrBlank()) {
            titleView.visibility = View.GONE
        } else {
            titleView.text = title
        }
        view.findViewById<TextView>(R.id.dialogBody).text = body
        val actionView = view.findViewById<TextView>(R.id.dialogAction)
        actionView.text = action
        val box = AlertDialog.Builder(context)
            .setView(view)
            .create()
        box.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        actionView.setOnClickListener {
            box.dismiss()
            onAction?.invoke()
        }
        runCatching { box.show() }
        return box
    }
}
