package local.links;

import org.gradle.api.provider.ValueSource;
import org.gradle.api.provider.ValueSourceParameters;

import java.time.LocalDateTime;

public abstract class LinkCheckDay implements ValueSource<String, ValueSourceParameters.None> {

    /**
     * The day of the link check, in the time zone of the machine. A day of the check starts at 4am, and not at
     * midnight. See {@link CheckExternalLinks#getDay()}.
     */
    @Override
    public String obtain() {
        return LocalDateTime.now().minusHours(4).toLocalDate().toString();
    }
}
