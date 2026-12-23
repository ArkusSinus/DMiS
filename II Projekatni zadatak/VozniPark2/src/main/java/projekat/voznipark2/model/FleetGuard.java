package projekat.voznipark2.model;

import jakarta.persistence.*;

@Entity
@Table(name = "fleet_guard")
public class FleetGuard {

    @Id
    private Integer id;

    @Version
    private long version;

    public FleetGuard() {
    }

    public Integer getId() {
        return id;
    }

    public long getVersion() {
        return version;
    }
}