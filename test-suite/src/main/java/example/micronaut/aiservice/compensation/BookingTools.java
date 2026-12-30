package example.micronaut.aiservice.compensation;

import dev.langchain4j.agent.tool.CompensateFor;
import dev.langchain4j.agent.tool.Tool;
import jakarta.inject.Singleton;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Singleton
public class BookingTools {

    private final Set<String> flights = ConcurrentHashMap.newKeySet();

    @Tool("Books a flight")
    public String bookFlight(String flight) {
        if (!flights.add(flight)) {
            throw new IllegalStateException(flight + " is already booked"); // <1>
        }
        return "Booked " + flight;
    }

    @CompensateFor("bookFlight") // <2>
    public void cancelFlight(String flight) {
        flights.remove(flight);
    }

    @Tool("Pays the bookings")
    public String pay() {
        throw new IllegalStateException("The card was declined"); // <3>
    }

    public Set<String> getFlights() {
        return Set.copyOf(flights);
    }
}
