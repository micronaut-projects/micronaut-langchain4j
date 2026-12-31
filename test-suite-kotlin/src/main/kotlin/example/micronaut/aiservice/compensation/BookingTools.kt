package example.micronaut.aiservice.compensation

import dev.langchain4j.agent.tool.CompensateFor
import dev.langchain4j.agent.tool.Tool
import jakarta.inject.Singleton
import java.util.concurrent.ConcurrentHashMap

@Singleton
class BookingTools {

    private val booked = ConcurrentHashMap.newKeySet<String>()

    val flights: Set<String>
        get() = booked.toSet()

    @Tool("Books a flight")
    fun bookFlight(flight: String): String {
        check(booked.add(flight)) { "$flight is already booked" } // <1>
        return "Booked $flight"
    }

    @CompensateFor("bookFlight") // <2>
    fun cancelFlight(flight: String) {
        booked.remove(flight)
    }

    @Tool("Pays the bookings")
    fun pay(): String = throw IllegalStateException("The card was declined") // <3>
}
