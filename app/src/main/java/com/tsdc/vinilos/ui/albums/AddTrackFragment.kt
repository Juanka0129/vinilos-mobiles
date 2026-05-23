package com.tsdc.vinilos.ui.albums

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.tsdc.vinilos.databinding.FragmentAddTrackBinding
import com.tsdc.vinilos.model.TrackRequest
import com.tsdc.vinilos.viewmodel.AlbumViewModel

class AddTrackFragment : Fragment() {

    private var _b: FragmentAddTrackBinding? = null
    private val b get() = _b!!

    private val viewModel: AlbumViewModel by viewModels()
    private val args: AddTrackFragmentArgs by navArgs()

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?) =
        FragmentAddTrackBinding.inflate(i, c, false).also { _b = it }.root

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        loadCurrentTracks()
        setupButtons()
        observeViewModel()
    }

    private fun loadCurrentTracks() {
        viewModel.fetchAlbum(args.albumId)

        viewModel.album.observe(viewLifecycleOwner) { album ->
            b.tvCurrentTracks.text =
                if (album.tracks.isEmpty()) {
                    "Sin tracks aún"
                } else {
                    album.tracks.mapIndexed { i, t ->
                        "${i + 1}. ${t.name}  ${t.duration}"
                    }.joinToString("\n")
                }
        }
    }

    private fun setupButtons() {
        b.btnAdd.setOnClickListener { validateAndSubmit() }

        b.btnCancel.setOnClickListener {
            findNavController().popBackStack()
        }
    }

    private fun validateAndSubmit() {
        clearValidationErrors()

        val name = b.etTrackName.text.toString().trim()
        val duration = b.etDuration.text.toString().trim()

        if (name.isEmpty()) {
            val message = "El nombre es obligatorio"
            b.tilTrackName.error = message
            showFormError(message)
            return
        }

        if (duration.isEmpty()) {
            val message = "La duración es obligatoria"
            b.tilDuration.error = message
            showFormError(message)
            return
        }

        if (!duration.matches(Regex("\\d{1,2}:\\d{2}"))) {
            val message = "Formato inválido. Usa mm:ss"
            b.tilDuration.error = message
            showFormError(message)
            return
        }

        viewModel.addTrack(
            args.albumId,
            TrackRequest(name, duration)
        )
    }

    private fun observeViewModel() {

        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            b.progressBar.isVisible = loading
            b.btnAdd.isEnabled = !loading
        }

        viewModel.success.observe(viewLifecycleOwner) { msg ->
            msg?.let {
                Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
                findNavController().popBackStack()
            }
        }

        viewModel.error.observe(viewLifecycleOwner) { error ->
            b.tvAddTrackError.isVisible = error != null
            b.tvAddTrackError.text = error
            if (error != null) {
                Toast.makeText(requireContext(), error, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun clearValidationErrors() {
        b.tilTrackName.error = null
        b.tilDuration.error = null
        b.tvAddTrackError.isVisible = false
        b.tvAddTrackError.text = null
    }

    private fun showFormError(message: String) {
        b.tvAddTrackError.text = message
        b.tvAddTrackError.isVisible = true
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
