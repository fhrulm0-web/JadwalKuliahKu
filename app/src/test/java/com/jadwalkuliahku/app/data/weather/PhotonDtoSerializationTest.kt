package com.jadwalkuliahku.app.data.weather

import com.jadwalkuliahku.app.core.network.NetworkClient
import com.jadwalkuliahku.app.data.weather.dto.PhotonResponseDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotonDtoSerializationTest {

    private val json = NetworkClient.json

    @Test
    fun parsePhotonResponse_withPolnesSamarindaPayload_deserializesCorrectly() {
        val payload = """
            {
                "type": "FeatureCollection",
                "features": [
                    {
                        "type": "Feature",
                        "geometry": {
                            "coordinates": [117.1249465, -0.5339991],
                            "type": "Point"
                        },
                        "properties": {
                            "osm_id": 303288204,
                            "osm_type": "W",
                            "osm_key": "amenity",
                            "osm_value": "university",
                            "name": "Politeknik Negeri Samarinda",
                            "street": "Cipto Mangun Kusumo",
                            "district": "Gunung Panjang",
                            "city": "Samarinda",
                            "state": "Kalimantan Timur",
                            "country": "Indonesia",
                            "postcode": "75132",
                            "countrycode": "ID"
                        }
                    }
                ]
            }
        """.trimIndent()

        val response = json.decodeFromString<PhotonResponseDto>(payload)

        assertEquals("FeatureCollection", response.type)
        assertEquals(1, response.features.size)

        val feature = response.features[0]
        assertEquals("Feature", feature.type)

        assertNotNull(feature.geometry)
        assertEquals(117.1249465, feature.geometry?.longitude ?: 0.0, 0.0001)
        assertEquals(-0.5339991, feature.geometry?.latitude ?: 0.0, 0.0001)

        assertNotNull(feature.properties)
        val props = feature.properties!!
        assertEquals("Politeknik Negeri Samarinda", props.name)
        assertEquals("Samarinda", props.city)
        assertEquals("Kalimantan Timur", props.state)
        assertEquals("Indonesia", props.country)
        assertEquals("university", props.osmValue)
    }

    @Test
    fun parsePhotonResponse_withEmptyFeatures_deserializesEmptyList() {
        val payload = """
            {
                "type": "FeatureCollection",
                "features": []
            }
        """.trimIndent()

        val response = json.decodeFromString<PhotonResponseDto>(payload)
        assertTrue(response.features.isEmpty())
    }
}
