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
import com.tsdc.vinilos.databinding.FragmentCreateAlbumBinding
import com.tsdc.vinilos.model.AlbumRequest
import com.tsdc.vinilos.viewmodel.AlbumViewModel

class CreateAlbumFragment : Fragment() {

    private var _b: FragmentCreateAlbumBinding? = null
    private val b get() = _b!!

    private val viewModel: AlbumViewModel by viewModels()

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?) =
        FragmentCreateAlbumBinding.inflate(i, c, false).also { _b = it }.root

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupButtons()
        observeViewModel()
    }

    private fun setupButtons() {
        b.btnSave.setOnClickListener { validateAndSubmit() }
        b.btnCancel.setOnClickListener { findNavController().popBackStack() }
    }

    private fun validateAndSubmit() {
        clearValidationErrors()

        val name = b.etName.text.toString().trim()
        val cover = b.etCover.text.toString().trim()
        val date = b.etDate.text.toString().trim()
        val label = b.spinnerLabel.selectedItem.toString()
        val genre = b.spinnerGenre.selectedItem.toString()
        val desc = b.etDescription.text.toString().trim()

        if (name.isEmpty()) {
            val message = "El nombre es obligatorio"
            b.tilName.error = message
            showFormError(message)
            return
        }

        if (cover.isEmpty()) {
            val message = "La URL de portada es obligatoria"
            b.tilCover.error = message
            showFormError(message)
            return
        }

        if (date.isEmpty()) {
            val message = "La fecha es obligatoria"
            b.tilDate.error = message
            showFormError(message)
            return
        }

        if (!date.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
            val message = "Formato inválido. Usa AAAA-MM-DD (ej. 1984-01-01)"
            b.tilDate.error = message
            showFormError(message)
            return
        }

        // La API espera ISO 8601 completo: "YYYY-MM-DDTHH:mm:ss.sssZ"
        val isoDate = "${date}T00:00:00.000Z"

        viewModel.createAlbum(
            AlbumRequest(
                name,
                cover,
                isoDate,
                genre,
                label,
                desc
            )
        )
    }

    private fun observeViewModel() {

        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            b.progressBar.isVisible = loading
            b.btnSave.isEnabled = !loading
        }

        viewModel.success.observe(viewLifecycleOwner) { msg ->
            msg?.let {
                Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
                findNavController().popBackStack()
            }
        }

        viewModel.error.observe(viewLifecycleOwner) { error ->
            b.tvCreateAlbumError.isVisible = error != null
            b.tvCreateAlbumError.text = error
            if (error != null) {
                Toast.makeText(requireContext(), error, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun clearValidationErrors() {
        b.tilName.error = null
        b.tilCover.error = null
        b.tilDate.error = null
        b.tvCreateAlbumError.isVisible = false
        b.tvCreateAlbumError.text = null
    }

    private fun showFormError(message: String) {
        b.tvCreateAlbumError.text = message
        b.tvCreateAlbumError.isVisible = true
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
