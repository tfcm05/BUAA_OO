import com.oocourse.library3.LibraryBookId;
import com.oocourse.library3.annotation.SendMessage;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

public class AppointmentOffice extends BookContainer {
    private final Map<String, Appointment> userIdToAppointments;
    private final Map<String, Appointment> userIdToAppointmentsHandled;

    public AppointmentOffice() {
        super();;
        userIdToAppointments = new HashMap<>();
        userIdToAppointmentsHandled = new HashMap<>();
    }

    public Iterator<Map.Entry<String, Appointment>> getAppointmentsIterator() {
        return userIdToAppointments.entrySet().iterator();
    }

    public boolean isAppointmentHandled(User user) {
        String userId = user.getUserId();
        return userIdToAppointmentsHandled.containsKey(userId);
    }

    public LibraryBookId getIdHandled(User user) {
        String userId = user.getUserId();
        return (LibraryBookId) userIdToAppointmentsHandled.get(userId).getIsbn();
    }

    public boolean isAppointed(User user) {
        String userId = user.getUserId();
        return userIdToAppointmentsHandled.containsKey(userId)
            || userIdToAppointments.containsKey(userId);
    }

    public void addAppointment(Appointment appointment) {
        String userId = appointment.getUser().getUserId();
        userIdToAppointments.put(userId, appointment);
    }

    public void handleAppointment(Appointment appointment, LibraryBookId id, LocalDate startDate) {
        appointment.handleAppointment(id, startDate);
        String userId = appointment.getUser().getUserId();
        userIdToAppointmentsHandled.put(userId, appointment);
    }

    public void completeAppointment(User user) {
        String userId = user.getUserId();
        userIdToAppointmentsHandled.remove(userId);
    }

    public Set<LibraryBookId> clearInvaildAppointments(LocalDate todayDate) {
        int todayDay = todayDate.getDayOfYear();
        Set<LibraryBookId> invaildIds = new HashSet<>();
        Iterator<Map.Entry<String, Appointment>> iterator;
        iterator = userIdToAppointmentsHandled.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Appointment> entry = iterator.next();
            Appointment appointment = entry.getValue();
            if (todayDay - appointment.getStartDay() >= 5) {
                invaildIds.add((LibraryBookId) appointment.getIsbn());
                appointment.getUser().changeScore(-15);
                iterator.remove();
            }
        }
        return invaildIds;
    }

    @SendMessage(from = "AppointmentOffice", to = "BookShelf")
    void handleOrder() {}

    @SendMessage(from = "BookShelf", to = "AppointmentOffice")
    void moveBook() {}
}