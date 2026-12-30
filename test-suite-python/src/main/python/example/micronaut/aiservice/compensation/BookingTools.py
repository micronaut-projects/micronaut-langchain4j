from dev.langchain4j.agent.tool import CompensateFor, Tool
from jakarta.inject import Singleton
from java.lang import IllegalStateException


@Singleton
class BookingTools:

    def __init__(self):
        self.flights = []

    @Tool("Books a flight")
    def bookFlight(self, flight: str) -> str:
        self.flights.append(flight)
        return "Booked " + flight

    @CompensateFor("bookFlight")  # <1>
    def cancelFlight(self, flight: str) -> None:
        self.flights.remove(flight)

    @Tool("Pays the bookings")
    def pay(self) -> str:
        raise IllegalStateException("The card was declined")  # <2>

    def booked(self) -> str:
        return ",".join(self.flights)
