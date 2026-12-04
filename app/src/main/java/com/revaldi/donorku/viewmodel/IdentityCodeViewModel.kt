package com.revaldi.donorku.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.revaldi.donorku.data.repository.IdentityCodeRepository
import com.revaldi.donorku.utils.Resource

class IdentityCodeViewModel : ViewModel() {
    private val repository = IdentityCodeRepository()
    private val _identifier = MutableLiveData<Resource<String?>>()
    val identifier: LiveData<Resource<String?>> = _identifier

    fun load(isRegistration: Boolean) {
        _identifier.value = Resource.Loading
        repository.loadIdentifier(isRegistration) { result ->
            result.onSuccess { _identifier.postValue(Resource.Success(it)) }
                .onFailure {
                    _identifier.postValue(
                        Resource.Error(it.localizedMessage ?: "Kode tidak dapat dimuat", it)
                    )
                }
        }
    }
}
