package example.micronaut.aiservice.compensation

import dev.langchain4j.agent.tool.CompensateFor
import dev.langchain4j.agent.tool.Tool
import groovy.transform.CompileStatic
import jakarta.inject.Singleton

import java.util.concurrent.ConcurrentHashMap

@Singleton
@CompileStatic
class BookingTools {

    private final Set<String> flights = ConcurrentHashMap.newKeySet()

    @Tool("Books a flight")
    String bookFlight(String flight) {
        if (!flights.add(flight)) {
            throw new IllegalStateException(flight + " is already booked") // <1>
        }
        return "Booked " + flight
    }

    @CompensateFor("bookFlight") // <2>
    void cancelFlight(String flight) {
        flights.remove(flight)
    }

    @Tool("Pays the bookings")
    String pay() {
        throw new IllegalStateException("The card was declined") // <3>
    }

    Set<String> getFlights() {
        return Set.copyOf(flights)
    }
}
