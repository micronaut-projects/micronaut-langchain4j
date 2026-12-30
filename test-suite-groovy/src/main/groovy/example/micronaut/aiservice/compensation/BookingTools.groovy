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
        flights.add(flight)
        return "Booked " + flight
    }

    @CompensateFor("bookFlight") // <1>
    void cancelFlight(String flight) {
        flights.remove(flight)
    }

    @Tool("Pays the bookings")
    String pay() {
        throw new IllegalStateException("The card was declined") // <2>
    }

    Set<String> getFlights() {
        return Set.copyOf(flights)
    }
}
