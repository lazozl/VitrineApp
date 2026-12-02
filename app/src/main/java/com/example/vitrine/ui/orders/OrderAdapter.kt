package com.example.vitrine.ui.orders

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.vitrine.R
import com.example.vitrine.data.model.Order

class OrderAdapter(
    private var orderList: List<Order>,
    private val onItemClick: (Order) -> Unit
) : RecyclerView.Adapter<OrderAdapter.OrderViewHolder>() {

    class OrderViewHolder(v: View) : RecyclerView.ViewHolder(v) {
        val tvOrderNumber: TextView = v.findViewById(R.id.tvOrderNumber)
        val tvStatus: TextView = v.findViewById(R.id.tvStatus)
        val tvItems: TextView = v.findViewById(R.id.tvItems)
        val tvTotal: TextView = v.findViewById(R.id.tvTotal)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_order, parent, false)
        return OrderViewHolder(view)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        val order = orderList[position]

        // newest order is first, so number them from the bottom
        holder.tvOrderNumber.text = "Order #${orderList.size - position}"
        holder.tvStatus.text = order.status
        holder.tvTotal.text = "Total: ${order.total_amount} SAR"

        var itemsText = ""
        for (item in order.order_items) {
            if (itemsText != "") {
                itemsText += "\n"
            }
            itemsText += "${item.quantity} x ${item.product_name}"
        }
        holder.tvItems.text = itemsText

        holder.itemView.setOnClickListener { onItemClick(order) }
    }

    override fun getItemCount(): Int = orderList.size

    fun updateList(newList: List<Order>) {
        orderList = newList
        notifyDataSetChanged()
    }
}
