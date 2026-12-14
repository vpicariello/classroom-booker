package com.github.vpicariello.view.calendar;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.time.temporal.WeekFields;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * @brief Monthly calendar widget supporting animated month navigation, touchpad
 * swipe, localized weekday headers, and custom day cells (FI4.1).
 *
 * @author Flavia
 */
public class BookingCalendarPane extends VBox {

    /**
     * @brief Pixel spacing between day cells inside the calendar grid.
     */
    public static final int INSIDE_DAY_GAP = 1;

    /**
     * @brief Outer horizontal and bottom margin around the calendar grid.
     */
    public static final int OUTSIDE_DAY_GAP = 0;

    /**
     * @brief Duration of the horizontal slide animation when switching months.
     */
    public static final Duration SWIPE_DURATION = Duration.millis(240);
    private static final double TOUCHPAD_SWIPE_THRESHOLD = 60.0;

    //Locale used to format month and weekday names (e.g., Locale.ITALIAN).
    private final Locale locale;
    //Factory creating a CalendarCell for each date shown in the 6x7 grid.
    private final Function<LocalDate, CalendarCell> cellFactory;
    //Optional clock supplier used to detect and highlight today's cell.
    private Supplier<Clock> clockSupplier;
    //Observable property storing the currently displayed YearMonth.
    private final ObjectProperty<YearMonth> currentMonth = new SimpleObjectProperty<>();

    //Header label displaying the current month and year (e.g., "Dicembre 2026").
    private final Label monthLabel;
    //Quick-jump button returning the calendar to the current month.
    private final Button todayButton;
    //Clipped container holding the currently visible days grid (and the incoming grid during slide animations).
    private final StackPane gridViewport;
    //Current 6x7 grid containing the 42 day cells.
    private GridPane daysGrid;

    //True while a month-change slide animation is running (blocks overlapping navigations).
    private boolean isAnimating = false;
    //Guard flag preventing duplicate animations when currentMonth is updated internally.
    private boolean suppressMonthListener = false;
    //Accumulated horizontal touchpad scroll distance until TOUCHPAD_SWIPE_THRESHOLD is reached.
    private double accumulatedScrollX = 0.0;

    /**
     * @brief Creates a monthly calendar pane starting from `startMonth`.
     * @param locale Locale used for month and weekday names (e.g.
     * `Locale.ITALIAN`).
     * @param startMonth Initial `YearMonth` to display.
     * @param cellFactory Factory creating a `CalendarCell` for each visible
     * `LocalDate`.
     */
    public BookingCalendarPane(Locale locale, YearMonth startMonth, Function<LocalDate, CalendarCell> cellFactory) {
        this.locale = Objects.requireNonNull(locale, "locale must not be null");
        Objects.requireNonNull(startMonth, "startMonth must not be null");
        this.cellFactory = Objects.requireNonNull(cellFactory, "cellFactory must not be null");

        this.monthLabel = new Label();
        this.todayButton = new Button("Oggi");

        getStyleClass().add("calendar-pane");
        setSpacing(8);
        setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        Pane header = buildHeader();

        Pane weekdayRow = buildWeekdayRow();
        VBox.setMargin(weekdayRow, new Insets(0, OUTSIDE_DAY_GAP, 0, OUTSIDE_DAY_GAP));

        this.gridViewport = new StackPane();
        gridViewport.getStyleClass().add("calendar-grid-viewport");
        gridViewport.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        VBox.setMargin(gridViewport, new Insets(INSIDE_DAY_GAP, OUTSIDE_DAY_GAP, OUTSIDE_DAY_GAP, OUTSIDE_DAY_GAP));
        VBox.setVgrow(gridViewport, Priority.ALWAYS);

        //Clip sliding grids cleanly to the viewport bounds.
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(gridViewport.widthProperty());
        clip.heightProperty().bind(gridViewport.heightProperty());
        gridViewport.setClip(clip);

        this.daysGrid = createDaysGrid();
        gridViewport.getChildren().add(daysGrid);

        getChildren().addAll(header, weekdayRow, gridViewport);

        currentMonth.addListener(new ChangeListener<YearMonth>() {
            @Override
            public void changed(ObservableValue<? extends YearMonth> obs, YearMonth oldVal, YearMonth newVal) {
                if (newVal != null && !suppressMonthListener) {
                    int direction = (oldVal != null) ? newVal.compareTo(oldVal) : 0;
                    if (direction != 0 && gridViewport.getWidth() > 0) {
                        animateMonthChange(newVal, direction > 0 ? 1 : -1);
                    } else {
                        populateGrid(daysGrid, newVal);
                        updateMonthLabel(newVal);
                    }
                }
            }
        });

        suppressMonthListener = true;
        currentMonth.set(startMonth);
        suppressMonthListener = false;
        updateMonthLabel(startMonth);
        populateGrid(daysGrid, startMonth);

        configureTouchpadSwipe();
    }

    //Listens to horizontal touchpad scroll gestures to navigate between months.
    private void configureTouchpadSwipe() {
        gridViewport.addEventFilter(ScrollEvent.SCROLL, new EventHandler<ScrollEvent>() {
            @Override
            public void handle(ScrollEvent event) {
                //Ignore pure vertical wheel/trackpad scrolling so vertical scrolling inside cells still works.
                if (Math.abs(event.getDeltaX()) <= Math.abs(event.getDeltaY()) && Math.abs(event.getDeltaY()) > 1.0) {
                    return;
                }
                if (isAnimating) {
                    event.consume();
                    return;
                }
                accumulatedScrollX += event.getDeltaX();
                if (Math.abs(accumulatedScrollX) >= TOUCHPAD_SWIPE_THRESHOLD) {
                    int direction = accumulatedScrollX < 0 ? 1 : -1;
                    accumulatedScrollX = 0.0;
                    navigateByMonths(direction);
                    event.consume();
                }
            }
        });

        gridViewport.addEventFilter(ScrollEvent.SCROLL_FINISHED, new EventHandler<ScrollEvent>() {
            @Override
            public void handle(ScrollEvent event) {
                accumulatedScrollX = 0.0;
            }
        });
    }

    //Builds the top bar with previous/next month arrows and centered month label.
    private Pane buildHeader() {
        FontIcon iconPrev = new FontIcon(Feather.FTH_ARROW_LEFT);
        iconPrev.setIconSize(18);

        Button prevBtn = new Button("", iconPrev);
        prevBtn.getStyleClass().add("calendar-header-button");
        prevBtn.setOnAction(new EventHandler<ActionEvent>() {
            @Override
            public void handle(ActionEvent event) {
                navigateByMonths(-1);
            }
        });

        todayButton.getStyleClass().add("calendar-today-button");
        todayButton.setMinWidth(Region.USE_PREF_SIZE);
        todayButton.setOnAction(new EventHandler<ActionEvent>() {
            @Override
            public void handle(ActionEvent event) {
                navigateToMonth(getTodayMonth());
            }
        });

        FontIcon iconNext = new FontIcon(Feather.FTH_ARROW_RIGHT);
        iconNext.setIconSize(18);

        Button nextBtn = new Button("", iconNext);
        nextBtn.getStyleClass().add("calendar-header-button");
        nextBtn.setOnAction(new EventHandler<ActionEvent>() {
            @Override
            public void handle(ActionEvent event) {
                navigateByMonths(1);
            }
        });

        HBox rightControls = new HBox(8, todayButton, nextBtn);
        rightControls.setAlignment(Pos.CENTER_RIGHT);
        rightControls.setPickOnBounds(false);
        rightControls.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

        StackPane.setAlignment(prevBtn, Pos.CENTER_LEFT);
        StackPane.setMargin(prevBtn, new Insets(12, 0, 12, 16));

        monthLabel.getStyleClass().add("calendar-month-label");
        StackPane.setAlignment(monthLabel, Pos.CENTER);
        StackPane.setMargin(monthLabel, new Insets(12, 8, 12, 8));

        StackPane.setAlignment(rightControls, Pos.CENTER_RIGHT);
        StackPane.setMargin(rightControls, new Insets(12, 16, 12, 0));

        StackPane header = new StackPane(prevBtn, monthLabel, rightControls);
        header.getStyleClass().add("calendar-header");
        return header;
    }

    //Builds the 7-column weekday header row localized using locale.
    private GridPane buildWeekdayRow() {
        GridPane row = new GridPane();
        row.getStyleClass().add("calendar-weekday-row");
        row.setHgap(INSIDE_DAY_GAP);
        DayOfWeek firstDay = WeekFields.of(locale).getFirstDayOfWeek();

        for (int col = 0; col < 7; col++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 7.0);
            cc.setHgrow(Priority.ALWAYS);
            cc.setFillWidth(true);
            row.getColumnConstraints().add(cc);

            DayOfWeek dow = firstDay.plus(col);
            Label lbl = new Label(dow.getDisplayName(TextStyle.SHORT, locale));
            lbl.getStyleClass().add("calendar-weekday-label");
            if (dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY) {
                lbl.getStyleClass().add("calendar-weekday-label-weekend");
            }
            lbl.setMaxWidth(Double.MAX_VALUE);
            lbl.setAlignment(Pos.CENTER);
            row.add(lbl, col, 0);
        }
        return row;
    }

    //Creates an empty 6x7 GridPane with equal column widths and row heights.
    private GridPane createDaysGrid() {
        GridPane grid = new GridPane();
        grid.getStyleClass().add("calendar-days-grid");
        grid.setPadding(new Insets(INSIDE_DAY_GAP));
        grid.setHgap(INSIDE_DAY_GAP);
        grid.setVgap(INSIDE_DAY_GAP);
        grid.setPrefSize(Region.USE_COMPUTED_SIZE, Region.USE_COMPUTED_SIZE);
        grid.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        for (int col = 0; col < 7; col++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 7.0);
            cc.setHgrow(Priority.ALWAYS);
            cc.setFillWidth(true);
            grid.getColumnConstraints().add(cc);
        }
        for (int row = 0; row < 6; row++) {
            RowConstraints rc = new RowConstraints();
            rc.setPercentHeight(100.0 / 6.0);
            rc.setVgrow(Priority.ALWAYS);
            rc.setFillHeight(true);
            grid.getRowConstraints().add(rc);
        }
        return grid;
    }

    //Moves the displayed month forward or backward by deltaMonths.
    private void navigateByMonths(int deltaMonths) {
        if (currentMonth.get() == null) {
            return;
        }
        navigateToMonth(currentMonth.get().plusMonths(deltaMonths));
    }

    //Moves the displayed month directly to targetMonth with the appropriate slide direction.
    private void navigateToMonth(YearMonth targetMonth) {
        if (isAnimating || currentMonth.get() == null || targetMonth == null || targetMonth.equals(currentMonth.get())) {
            return;
        }
        int direction = targetMonth.compareTo(currentMonth.get()) > 0 ? 1 : -1;
        suppressMonthListener = true;
        currentMonth.set(targetMonth);
        suppressMonthListener = false;

        //Animate only if the calendar is visible on screen (width > 0); otherwise (e.g., on startup or while hidden) update immediately.
        if (gridViewport.getWidth() > 0) {
            animateMonthChange(targetMonth, direction);
        } else {
            updateMonthLabel(targetMonth);
            populateGrid(daysGrid, targetMonth);
        }
    }

    //Returns the current calendar month using clockSupplier when configured.
    private YearMonth getTodayMonth() {
        Clock clock = clockSupplier != null ? clockSupplier.get() : null;
        return clock != null ? YearMonth.now(clock) : YearMonth.now();
    }

    //Slides out the current month grid and slides in the new month grid (+1 next, -1 previous).
    private void animateMonthChange(YearMonth targetMonth, int direction) {
        isAnimating = true;
        updateMonthLabel(targetMonth);

        double width = gridViewport.getWidth();
        final GridPane outgoingGrid = daysGrid;
        final GridPane incomingGrid = createDaysGrid();
        populateGrid(incomingGrid, targetMonth);

        incomingGrid.setTranslateX(direction * width);
        gridViewport.getChildren().add(incomingGrid);

        TranslateTransition outSlide = new TranslateTransition(SWIPE_DURATION, outgoingGrid);
        outSlide.setFromX(0);
        outSlide.setToX(-direction * width);

        TranslateTransition inSlide = new TranslateTransition(SWIPE_DURATION, incomingGrid);
        inSlide.setFromX(direction * width);
        inSlide.setToX(0);

        ParallelTransition transition = new ParallelTransition(outSlide, inSlide);
        transition.setOnFinished(new EventHandler<ActionEvent>() {
            @Override
            public void handle(ActionEvent event) {
                gridViewport.getChildren().remove(outgoingGrid);
                incomingGrid.setTranslateX(0);
                daysGrid = incomingGrid;
                isAnimating = false;
            }
        });
        transition.play();
    }

    //Formats the month header label with a capitalized first letter (e.g. "Dicembre 2026").
    private void updateMonthLabel(YearMonth ym) {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMMM yyyy", locale);
        String formatted = ym.format(fmt);
        formatted = Character.toUpperCase(formatted.charAt(0)) + formatted.substring(1);
        monthLabel.setText(formatted);
        todayButton.setDisable(ym.equals(getTodayMonth()));
    }

    //Fills a 6x7 grid with 42 CalendarCells starting from the Monday of the first visible week.
    private void populateGrid(GridPane targetGrid, YearMonth ym) {
        targetGrid.getChildren().clear();

        DayOfWeek firstDayOfWeek = WeekFields.of(locale).getFirstDayOfWeek();
        LocalDate firstOfMonth = ym.atDay(1);
        int leadingBlanks = (firstOfMonth.getDayOfWeek().getValue() - firstDayOfWeek.getValue() + 7) % 7;
        LocalDate gridStart = firstOfMonth.minusDays(leadingBlanks);

        LocalDate today = (clockSupplier != null) ? LocalDate.now(clockSupplier.get()) : null;

        for (int i = 0; i < 42; i++) {
            LocalDate date = gridStart.plusDays(i);
            int col = i % 7;
            int row = i / 7;
            boolean inCurrentMonth = date.getMonth().equals(ym.getMonth());

            CalendarCell cell = cellFactory.apply(date);
            cell.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

            GridPane.setHgrow(cell, Priority.ALWAYS);
            GridPane.setVgrow(cell, Priority.ALWAYS);
            GridPane.setFillWidth(cell, true);
            GridPane.setFillHeight(cell, true);

            if (!inCurrentMonth) {
                cell.getStyleClass().add("calendar-cell-other-month");
            }
            if (Objects.equals(today, date)) {
                cell.getStyleClass().add("calendar-cell-today");
            }

            targetGrid.add(cell, col, row);
        }
    }

    /**
     * @brief Rebuilds all 42 day cells of the currently displayed month.
     *
     * Called by `BookingPaneController` whenever calendar contents change (e.g.
     * after creating or deleting a booking, changing filters, or updating the
     * selected booking highlight).
     */
    public void refreshCells() {
        if (currentMonth.get() != null) {
            populateGrid(daysGrid, currentMonth.get());
        }
    }

    /**
     * @brief Returns the observable property holding the currently displayed
     * `YearMonth`.
     *
     * Allows `BookingPaneController` to read the visible month, jump to another
     * month (e.g. when filtering by date), or listen for month changes.
     *
     * @return Current month `ObjectProperty`.
     */
    public ObjectProperty<YearMonth> currentMonthProperty() {
        return currentMonth;
    }

    /**
     * @brief Sets the clock supplier used to detect today's date and apply the
     * `calendar-cell-today` style to the matching cell.
     * @param clockSupplier Supplier returning the active `Clock` (aligned with
     * `Archive`).
     */
    public void setClockSupplier(Supplier<Clock> clockSupplier) {
        this.clockSupplier = clockSupplier;
        refreshCells();
        if (currentMonth.get() != null) {
            todayButton.setDisable(currentMonth.get().equals(getTodayMonth()));
        }
    }
}
