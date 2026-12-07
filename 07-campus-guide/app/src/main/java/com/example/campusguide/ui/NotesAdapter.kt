package com.example.campusguide.ui

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.campusguide.R
import com.example.campusguide.data.CampusNote
import com.example.campusguide.databinding.ItemNoteBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NotesAdapter(private val open: (CampusNote) -> Unit, private val favorite: (CampusNote) -> Unit) :
    ListAdapter<CampusNote, NotesAdapter.Holder>(object : DiffUtil.ItemCallback<CampusNote>() {
        override fun areItemsTheSame(old: CampusNote, new: CampusNote) = old.id == new.id
        override fun areContentsTheSame(old: CampusNote, new: CampusNote) = old == new
    }) {
    override fun onCreateViewHolder(parent: ViewGroup, type: Int) = Holder(ItemNoteBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    inner class Holder(private val binding: ItemNoteBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(note: CampusNote) {
            binding.textCategory.text = note.category
            binding.textCategory.setTextColor(ContextCompat.getColor(itemView.context, R.color.muted))
            binding.textTitle.text = note.title
            binding.textPreview.text = note.body.replace('\n', ' ')
            binding.textUpdated.text = SimpleDateFormat("d MMM yyyy", Locale.forLanguageTag("ru")).format(Date(note.updatedAt))
            binding.buttonFavorite.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(itemView.context, if (note.favorite) R.color.services else R.color.muted))
            binding.buttonFavorite.setBackgroundResource(android.R.color.transparent)
            binding.buttonFavorite.setImageResource(if (note.favorite) R.drawable.ic_star_filled else R.drawable.ic_star)
            binding.buttonFavorite.contentDescription = itemView.context.getString(if (note.favorite) R.string.favorite_remove else R.string.favorite_add)
            binding.buttonFavorite.setOnClickListener { favorite(note) }
            binding.root.setOnClickListener { open(note) }
        }
    }
}
