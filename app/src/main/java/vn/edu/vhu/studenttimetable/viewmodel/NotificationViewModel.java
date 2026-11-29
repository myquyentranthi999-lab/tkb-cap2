package vn.edu.vhu.studenttimetable.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.List;

import vn.edu.vhu.studenttimetable.data.TimetableRepository;
import vn.edu.vhu.studenttimetable.model.NotificationItem;

public class NotificationViewModel extends ViewModel {

    private final TimetableRepository repository;

    private final MutableLiveData<List<NotificationItem>> notifications = new MutableLiveData<>();
    private final MutableLiveData<Integer> unreadCount = new MutableLiveData<>();

    public NotificationViewModel() {
        this.repository = TimetableRepository.getInstance();
        refresh();
    }

    public LiveData<List<NotificationItem>> getNotifications() { return notifications; }
    public LiveData<Integer> getUnreadCount() { return unreadCount; }

    public void refresh() {
        notifications.setValue(repository.getAllNotifications());
        unreadCount.setValue(repository.getUnreadNotificationCount());
    }

    public void markAllAsRead() {
        repository.markAllNotificationsAsRead();
        refresh();
    }

    public void markAsRead(String id) {
        repository.markNotificationAsRead(id);
        refresh();
    }

    public void clearAll() {
        repository.clearAllNotifications();
        refresh();
    }

    public void deleteNotification(String id) {
        repository.deleteNotification(id);
        refresh();
    }
}
