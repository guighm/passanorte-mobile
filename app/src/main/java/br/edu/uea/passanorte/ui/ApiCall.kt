package br.edu.uea.passanorte.ui

import br.edu.uea.passanorte.R
import br.edu.uea.passanorte.AppLanguage
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

typealias ApiError = br.edu.uea.passanorte.data.ApiError

/** executa a chamada e normaliza exceções em Result. */
suspend fun <T> apiCall(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: HttpException) {
    Result.failure(ApiError.from(e))
} catch (e: IOException) {
    Result.failure(ApiError.from(e))
} catch (e: ApiError) {
    Result.failure(e)
} catch (e: Exception) {
    Result.failure(ApiError(code = "unexpected", message = AppLanguage.text(R.string.error_unexpected), httpStatus = 0))
}
