package com.example.vitrine.ui.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.vitrine.R
import com.example.vitrine.data.model.Category

class CategoryAdapter(var categoryList : List<Category>) : RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder>() {
    class CategoryViewHolder(v: View) : RecyclerView.ViewHolder(v) {
        val categoryName: TextView = v.findViewById(R.id.categoryName)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_category, parent, false)
        return CategoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: CategoryViewHolder, position: Int) {
        val category = categoryList[position]
        holder.categoryName.setText(category.name)
    }

    override fun getItemCount(): Int {
        return categoryList.size
    }

    fun updateList(newList: List<Category>) {
        categoryList = newList
        notifyDataSetChanged()
    }

}