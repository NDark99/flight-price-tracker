package pl.flighttracker.notifier;

/** Gotowy mail do wyslania. */
public record Mail(String subject, String body) {
}
