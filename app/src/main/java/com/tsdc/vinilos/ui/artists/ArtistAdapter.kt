package com.tsdc.vinilos.ui.artists

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.tsdc.vinilos.R
import com.tsdc.vinilos.databinding.ItemArtistBinding
import com.tsdc.vinilos.model.Artist
import com.tsdc.vinilos.model.ArtistDateType

class ArtistAdapter(
    private val onClick: (Artist) -> Unit
) : RecyclerView.Adapter<ArtistAdapter.VH>() {

    private val allItems = mutableListOf<Artist>()
    private val items = mutableListOf<Artist>()

    inner class VH(private val b: ItemArtistBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(artist: Artist) {
            b.txtArtistName.text = artist.name
            b.txtArtistSubtitle.text = buildSubtitle(artist)

            Glide.with(b.imgArtist.context)
                .load(artist.image.ifEmpty { null })
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.ic_menu_gallery)
                .centerCrop()
                .into(b.imgArtist)

            b.root.setOnClickListener { onClick(artist) }
        }

        private fun buildSubtitle(artist: Artist): String {
            if (artist.description.isNotBlank()) {
                return artist.description
            }
            val context = b.root.context
            return when (artist.dateType) {
                ArtistDateType.BIRTH -> context.getString(R.string.artist_birth_date, artist.date)
                ArtistDateType.CREATION -> context.getString(R.string.artist_creation_date, artist.date)
                ArtistDateType.UNKNOWN -> {
                    if (artist.date.isNotBlank()) {
                        context.getString(R.string.artist_generic_date, artist.date)
                    } else {
                        context.getString(R.string.artist_no_summary)
                    }
                }
            }
        }
    }

    fun submitList(data: List<Artist>) {
        allItems.clear()
        allItems.addAll(data)
        items.clear()
        items.addAll(data)
        notifyDataSetChanged()
    }

    fun filter(query: String) {
        items.clear()
        if (query.isBlank()) {
            items.addAll(allItems)
        } else {
            val q = query.trim().lowercase()
            items.addAll(allItems.filter { artist ->
                artist.name.lowercase().contains(q) ||
                    artist.description.lowercase().contains(q)
            })
        }
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemArtistBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])

    override fun getItemCount(): Int = items.size
}
