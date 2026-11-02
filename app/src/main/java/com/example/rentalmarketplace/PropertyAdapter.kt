
package com.example.rentalmarketplace

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class PropertyAdapter(
    context: Context,
    properties: List<Property>,
    private val showManagementActions: Boolean = false,
    private val onEdit: ((Property) -> Unit)? = null,
    private val onDelete: ((Property) -> Unit)? = null
) : ArrayAdapter<Property>(context, 0, properties) {

    override fun getView(
        position: Int,
        convertView: View?,
        parent: ViewGroup
    ): View {

        val view = convertView ?: LayoutInflater.from(context)
            .inflate(R.layout.item_property, parent, false)

        val property = getItem(position) ?: return view

        val name = view.findViewById<TextView>(
            R.id.itemPropertyName
        )

        val city = view.findViewById<TextView>(
            R.id.itemPropertyCity
        )

        val rent = view.findViewById<TextView>(
            R.id.itemPropertyRent
        )

        val managementActions = view.findViewById<LinearLayout>(
            R.id.itemManagementActions
        )

        val editButton = view.findViewById<Button>(
            R.id.btnEditListing
        )

        val deleteButton = view.findViewById<Button>(
            R.id.btnDeleteListing
        )

        name.text = property.name
        city.text = property.city
        rent.text = "$%,.2f / month".format(property.monthlyRent)

        managementActions.visibility =
            if (showManagementActions) View.VISIBLE else View.GONE

        editButton.setOnClickListener {
            onEdit?.invoke(property)
        }

        deleteButton.setOnClickListener {
            onDelete?.invoke(property)
        }

        return view
    }
}
