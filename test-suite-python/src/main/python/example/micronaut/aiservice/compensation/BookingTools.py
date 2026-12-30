from dev.langchain4j.agent.tool import CompensateFor, Tool
from jakarta.inject import Singleton
from java.lang import IllegalStateException


@Singleton
class BookingTools:

    def __init__(self):
        self.flights = []

    @Tool("Books a flight")
    def bookFlight(self, flight: str) -> str:
        if flight in self.flights:
            raise IllegalStateException(flight + " is already booked")  # <1>
        self.flights.append(flight)
        return "Booked " + flight

    @CompensateFor("bookFlight")  # <2>
    def cancelFlight(self, flight: str) -> None:
        self.flights.remove(flight)

    @Tool("Pays the bookings")
    def pay(self) -> str:
        raise IllegalStateException("The card was declined")  # <3>

    def booked(self) -> str:
        return ",".join(self.flights)
