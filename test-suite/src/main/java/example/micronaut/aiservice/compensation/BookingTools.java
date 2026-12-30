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
        flights.add(flight);
        return "Booked " + flight;
    }

    @CompensateFor("bookFlight") // <1>
    public void cancelFlight(String flight) {
        flights.remove(flight);
    }

    @Tool("Pays the bookings")
    public String pay() {
        throw new IllegalStateException("The card was declined"); // <2>
    }

    public Set<String> getFlights() {
        return Set.copyOf(flights);
    }
}
