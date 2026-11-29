package cl.myciclo.eva.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

internal interface OpenMeteoApi {
    @GET("v1/forecast")
    suspend fun consultar(
        @Query("latitude") latitud: Double,
        @Query("longitude") longitud: Double,
        @Query("current") campos: String,
        @Query("timezone") zona: String
    ): PronosticoDto
}

internal data class PronosticoDto(val current: TiempoActualDto?)
internal data class TiempoActualDto(
    @SerializedName("temperature_2m") val temperatura: Double?,
    @SerializedName("weather_code") val codigo: Int?
)

data class ClimaActual(val temperatura: Double, val condicion: String)

class ClimaRepository internal constructor(private val api: OpenMeteoApi) {
    constructor() : this(Retrofit.Builder()
        .baseUrl("https://api.open-meteo.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build().create(OpenMeteoApi::class.java))

    suspend fun consultar(): ClimaActual {
        val actual = api.consultar(-33.0246, -71.5518, "temperature_2m,weather_code", "America/Santiago").current
        val temperatura = requireNotNull(actual?.temperatura) { "No hay temperatura disponible." }
        require(temperatura.isFinite()) { "Temperatura inválida." }
        val condicion = when (actual.codigo) {
            0 -> "Despejado"
            1, 2 -> "Parcialmente nublado"
            3 -> "Nublado"
            45, 48 -> "Niebla"
            51, 53, 55, 56, 57 -> "Llovizna"
            61, 63, 65, 66, 67, 80, 81, 82 -> "Lluvia"
            71, 73, 75, 77, 85, 86 -> "Nieve"
            95, 96, 99 -> "Tormenta"
            else -> "Condición sin información"
        }
        return ClimaActual(temperatura, condicion)
    }
}
