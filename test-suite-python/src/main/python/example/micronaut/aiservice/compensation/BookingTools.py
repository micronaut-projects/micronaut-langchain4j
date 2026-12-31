from dev.langchain4j.agent.tool import CompensateFor, Tool
from jakarta.inject import Singleton
from java.lang import IllegalStateException
from java.util.concurrent import ConcurrentHashMap


@Singleton
class BookingTools:

    def __init__(self):
        self.flights = ConcurrentHashMap.newKeySet()

    @Tool("Books a flight")
    def bookFlight(self, flight: str) -> str:
        if not self.flights.add(flight):
            raise IllegalStateException(flight + " is already booked")  # <1>
        return "Booked " + flight

    @CompensateFor("bookFlight")  # <2>
    def cancelFlight(self, flight: str) -> None:
        self.flights.remove(flight)

    @Tool("Pays the bookings")
    def pay(self) -> str:
        raise IllegalStateException("The card was declined")  # <3>

    def booked(self) -> str:
        return ",".join(self.flights)
