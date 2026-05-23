package com.tsdc.vinilos.ui.collectors

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.navigation.fragment.findNavController
import com.tsdc.vinilos.databinding.FragmentCollectorsBinding
import com.tsdc.vinilos.viewmodel.CollectorViewModel

class CollectorsFragment : Fragment() {

    private var _b: FragmentCollectorsBinding? = null
    private val b get() = _b!!

    private val viewModel: CollectorViewModel by viewModels()
    private lateinit var adapter: CollectorAdapter

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?) =
        FragmentCollectorsBinding.inflate(i, c, false).also { _b = it }.root

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        setupButtons()
        setupSearch()
        observeViewModel()
    }

    private fun setupRecyclerView() {
        adapter = CollectorAdapter { collector ->
            findNavController().navigate(
                CollectorsFragmentDirections
                    .actionCollectorsToDetail(collector.id)
            )
        }

        b.rvCollectors.layoutManager = LinearLayoutManager(requireContext())
        b.rvCollectors.adapter = adapter
    }

    private fun setupButtons() {
        b.btnRetry.setOnClickListener { viewModel.refresh() }
    }

    private fun setupSearch() {
        b.etCollectorsSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                adapter.filter(s?.toString().orEmpty()) { renderListState() }
            }
            override fun afterTextChanged(e: Editable?) = Unit
        })
    }

    private fun observeViewModel() {
        viewModel.collectors.observe(viewLifecycleOwner) { collectors ->
            adapter.updateData(collectors) { renderListState() }
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            b.progressBar.isVisible = loading && adapter.itemCount == 0
            renderListState()
        }

        viewModel.error.observe(viewLifecycleOwner) { error ->
            b.tvError.isVisible  = error != null
            b.tvError.text       = error
            b.btnRetry.isVisible = error != null
            renderListState()
        }
    }

    private fun renderListState() {
        val count = adapter.itemCount
        b.rvCollectors.isVisible = count > 0
        b.tvCollectorsEmpty.isVisible = count == 0 &&
            viewModel.isLoading.value != true &&
            viewModel.error.value == null
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
