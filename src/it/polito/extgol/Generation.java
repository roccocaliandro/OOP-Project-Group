package it.polito.extgol;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType; // Added import
import jakarta.persistence.Enumerated; // Added import
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapKeyJoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Entity representing a generation within a Game of Life simulation.
 * Each generation records the game state of every cell on the board at its
 * given step.
 * 
 * Use createInitial(...) to construct the initial state (step 0), and
 * createNextGeneration(...) to
 * advance from a previous generation.
 */
@Entity
@Table(name = "generation", uniqueConstraints = @UniqueConstraint(columnNames = { "game_id", "step" }))
public class Generation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Sequential step index (0 for initial generation). */
    @Column(nullable = false)
    private Integer step;

    /** Owning Game instance. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "game_id", nullable = false)
    private Game game;

    /** Board context for boundary checks. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "board_id", nullable = false)
    private Board board;

    /**
     * Persistent map of each Cell to its alive state at this generation.
     * Keys are Cell entities; values are true for alive, false for dead.
     */
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "generation_state", joinColumns = {
            // This maps generation_state.generation_id → generation.id
            @JoinColumn(name = "generation_id", referencedColumnName = "id"),
            // These map generation_state.game_id → generation.game_id
            // generation_state.board_id → generation.board_id
            @JoinColumn(name = "game_id", referencedColumnName = "game_id"),
            @JoinColumn(name = "board_id", referencedColumnName = "board_id")
    })
    @MapKeyJoinColumn(name = "cell_id")
    @Column(name = "is_alive", nullable = false)
    private Map<Cell, Boolean> cellAlivenessStates = new HashMap<>();
    /**
 * Persistent map of each Cell to its energy state at this generation.
 * Keys are Cell entities; values are their lifePoints at this generation.
 */
@ElementCollection(fetch = FetchType.LAZY)
@CollectionTable(name = "generation_energy_state", joinColumns = {
        @JoinColumn(name = "generation_id", referencedColumnName = "id"),
        @JoinColumn(name = "game_id", referencedColumnName = "game_id"),
        @JoinColumn(name = "board_id", referencedColumnName = "board_id")
})
@MapKeyJoinColumn(name = "cell_id")
@Column(name = "life_points", nullable = false)
private Map<Cell, Integer> cellEnergyStates = new HashMap<>();
@Column(name = "event_type")
    private EventType eventType;

    public EventType getEventType() {
        return eventType;
    }

    public void setEventType(EventType eventType) {
        this.eventType = eventType;
    }


    // new 
        /**
     * Persistent map of each Cell to its energy state at this generation.
     * Keys are Cell entities; values are their lifePoints at this generation.
     */
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "generation_energy_state", joinColumns = {
            @JoinColumn(name = "generation_id", referencedColumnName = "id"),
            @JoinColumn(name = "game_id", referencedColumnName = "game_id"),
            @JoinColumn(name = "board_id", referencedColumnName = "board_id")
    })
    @MapKeyJoinColumn(name = "cell_id")
    @Column(name = "life_points", nullable = false)
    private Map<Cell, Integer> cellEnergyStates = new HashMap<>();

    /**
     * Persistent map of each Cell to its mood state at this generation.
     * Keys are Cell entities; values are their CellMood at this generation.
     */
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "generation_mood_state", joinColumns = {
            @JoinColumn(name = "generation_id", referencedColumnName = "id"),
            @JoinColumn(name = "game_id", referencedColumnName = "game_id"),
            @JoinColumn(name = "board_id", referencedColumnName = "board_id")
    })
    @MapKeyJoinColumn(name = "cell_id")
    @Enumerated(EnumType.STRING)
    @Column(name = "mood", nullable = false)
    private Map<Cell, CellMood> cellMoodStates = new HashMap<>();


    /**
     * Protected no-argument constructor required by JPA.
     *
     * This constructor is used by the persistence provider to create instances via
     * reflection.
     * Do not invoke directly in application code.
     */
    protected Generation() {
    }

    /**
     * Internal constructor used by factory methods to fully initialize a
     * Generation.
     *
     * @param game  the Game instance this generation belongs to
     * @param board the Board context capturing the cell layout for this generation
     * @param step  the zero-based index of this generation in the game sequence
     */
    protected Generation(Game game, Board board, int step) {
        this.game = game;
        this.board = board;
        this.step = step;
    }

    /**
     * Backward-compatible constructor for partial initialization.
     *
     * The Board reference will be set later by factory methods such as
     * createNextGeneration.
     *
     * @param game the Game instance this generation belongs to
     * @param step the zero-based index of this generation in the game sequence
     */
    protected Generation(Game game, int step) {
        this.game = game;
        this.step = step;
    }

    /**
     * Creates cells of a given type in place to the ones present at the coordinates
     *
     * @param coords list of coordinates whose Cells should be updated
     * @param type   the cell type to assign
     */
    public void setType(List<Coord> coords, CellType type) {
        Cell c;
        for (Coord coord : coords){
            c=board.getTile(coord).getCell();
            c.setType(type);
        }
    }

    /**
     * Creates the initial generation (step 0) with all cells dead,
     * captures their states, and records this generation in the game.
     *
     * @param game  the Game instance to initialize
     * @param board the Board context for the new generation
     * @return a new Generation representing step 0 with all cells set dead
     * @throws ExtendedGameOfLifeException
     */
    public static Generation createInitial(Game game, Board board) {
        game.clearGenerations();
        Generation init = new Generation(game, board, 0);
        init.snapCells();
        game.addGeneration(init, 0);
        return init;
    }

    /**
     * Creates the initial generation (step 0) with a specified subset of cells
     * alive,
     * captures their states, and records this generation in the game.
     *
     * @param game       the Game instance to initialize
     * @param board      the Board context for the new generation
     * @param aliveCells a list of coordinates for cells to set alive
     * @return a new Generation representing step 0 with the given cells alive
     */
    public static Generation createInitial(Game game, Board board, List<Coord> aliveCells) {
            Objects.requireNonNull(game, "Game cannot be null");
    Objects.requireNonNull(board, "Board cannot be null");
    Objects.requireNonNull(aliveCells, "aliveCoords cannot be null");

    game.clearGenerations();
    Generation init = new Generation(game, board, 0);
    
    // Set all specified cells as alive
    for (Coord coord : aliveCells) {
        Tile tile = board.getTile(coord);
        if (tile != null) {
            Cell cell = tile.getCell();
            cell.setAlive(true);
        }
    }
    
    init.snapCells();
    game.addGeneration(init, 0);
    return init;
    }

    /**
     * Advances from the given previous generation to the next step,
     * captures the new state snapshot, and appends it to the game history.
     *
     * @param prev the previous Generation to base the next upon, cannot be
     *             {@code null}
     * @return a new Generation representing the next sequential step
     */
    public static Generation createNextGeneration(Generation prev) {
        Objects.requireNonNull(prev, "Previous generation cannot be null");

        Generation next = new Generation(prev.getGame(), prev.getBoard(), prev.getStep() + 1);
        next.snapCells();
        prev.getGame().addGeneration(next, prev.getStep() + 1);
        return next;
    }

    /**
     * Captures the current state of every cell on the board
     * into the persistent cellAlivenessStates map and returns an unmodifiable
     * snapshot.
     *
     * Iterates over each Tile in the associated Board, validates that a Cell
     * exists on the tile, and records its isAlive value. After clearing any
     * previous state, it populates the map and returns an immutable copy.
     *
     * @return an unmodifiable Map of Cell to Boolean indicating each cell’s alive
     *         state
     * @throws ExtendedGameOfLifeException if any Tile does not contain a Cell
     */
    public Map<Cell, Boolean> snapCells() {
        cellAlivenessStates.clear();
        cellEnergyStates.clear(); // Also snap energy states
        cellMoodStates.clear(); // Also snap mood states
        for (Tile tile : board.getTiles()) {
            Cell cell = tile.getCell();
            if (cell == null) {
                throw new IllegalStateException("Each tile should hold a cell!");
            }
            cellAlivenessStates.put(cell, cell.isAlive());
            cellEnergyStates.put(cell, cell.getLifePoints()); // Snap energy
            cellMoodStates.put(cell, cell.getMood()); // Snap mood
        }
        cellAlivenessStates.put(cell, cell.isAlive());
        cellEnergyStates.put(cell, cell.getLifePoints()); // Nuovo
    }
    return Map.copyOf(cellAlivenessStates);
    }

    /**
     * Retrieves all cells that are marked as alive in this generation’s snapshot.
     *
     * Iterates over the internal map of Cell to Boolean, filters for entries
     * where the Boolean value is true, and collects the corresponding Cell keys.
     *
     * @return a Set of Cell instances that are alive in this generation
     */
    public Set<Cell> getAliveCells() {
        return cellAlivenessStates.entrySet().stream()
                .filter(Map.Entry::getValue)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }

    /**
     * Updates the alive/dead status for the given coordinates,
     * then snapshots these states into the persistent map.
     *
     * @param coords    list of coordinates whose Cells should be updated
     * @param aliveness the alive state to assign (true = alive, false = dead)
     */
    public void setState(List<Coord> coords, boolean aliveness) {

        for (Coord c : coords) {
            Cell cell = board.getTile(c).getCell();
            cell.setAlive(true);
        }
        this.snapCells();
    }

    /**
     * Returns the unique database identifier for this generation snapshot.
     *
     * @return the primary key of this Generation entity
     */
    public Long getId() {
        return id;
    }

    /**
     * Retrieves the zero-based index of this generation in the game sequence.
     *
     * @return the generation’s step number (0 for the initial generation)
     */
    public int getStep() {
        return step;
    }

    /**
     * Returns the Game instance that owns this generation.
     *
     * @return the parent Game to which this Generation belongs
     */
    public Game getGame() {
        return game;
    }

    /**
     * Sets the owning Game for this Generation.
     *
     * Establishes the back-reference from this Generation to its Game,
     * ensuring proper linkage when rebuilding or persisting the generation history.
     *
     * @param game the Game instance to associate with this Generation
     */
    public void setGame(Game game) {
        this.game = game;
    }

    /**
     * Returns the Board context used for this generation.
     *
     * @return the Board associated with this Generation
     */
    public Board getBoard() {
        return board;
    }

    // EXTENDED BEHAVIORS

    /**
     * Creates the initial generation (step 0) with coordinate-specified cell types
     * marked alive, captures their states, and registers the generation in the
     * game.
     *
     * @param game         the Game instance to initialize
     * @param board        the Board context for the new generation
     * @param cellTypesMap a map from Coord to CellType indicating which types to
     *                     create and set alive
     * @return a new Generation representing step 0 with the given cell types alive
     * @throws ExtendedGameOfLifeException if game, board, or cellTypesMap is null
     */
    public static Generation createInitial(Game game, Board board, Map<Coord, CellType> cellTypesMap) {
        Objects.requireNonNull(game, "Game cannot be null");
        Objects.requireNonNull(board, "Board cannot be null");
        Objects.requireNonNull(cellTypesMap, "cellTypesMap cannot be null");

        game.clearGenerations();
        Generation init = new Generation(game, board, 0);
        
        // Set cell types and make them alive by creating appropriate cell instances
        for (Map.Entry<Coord, CellType> entry : cellTypesMap.entrySet()) {
            Coord coord = entry.getKey();
            CellType type = entry.getValue();
            Tile tile = board.getTile(coord);

            if (tile != null) {
                Cell newCell;
                switch (type) {
                    case HIGHLANDER:
                        newCell = new Highlander(coord, tile, board, game);
                        break;
                    case LONER:
                        newCell = new Loner(coord, tile, board, game);
                        break;
                    case SOCIAL:
                        newCell = new Social(coord, tile, board, game);
                        break;
                    case BASIC:
                    default:
                        newCell = new Cell(coord, tile, board, game);
                        break;
                }
                newCell.setAlive(true);
                // newCell.setLifePoints(0); // As per GOL rules, rebirth resets to 0. Initial alive cells might also start at 0 or a default.
                                          // The test testR1VampireAbsorbsNaiveAndConverts sets lifepoints later.
                tile.setCell(newCell);
            }
        }
        
        init.snapCells(); // This will capture the states of the newly created cells
        game.addGeneration(init, 0);
        return init;
    }
    
    // Cattura lo stato di tutte le celle
    init.snapCells();
    
    // Aggiunge la generazione al gioco
    game.addGeneration(init, 0);
    
    return init;
}
    

    /**
     * Retrieves the current energy (lifePoints) values for all cells in this
     * generation.
     *
     * @return a Map from Cell to its Integer lifePoints value
     */
    public Map<Cell, Integer> getEnergyStates() {
        // Return the snapped energy states if available, otherwise compute them.
        // For consistency, it's better if snapCells also populates cellEnergyStates.
        if (cellEnergyStates.isEmpty() && board != null) { // If not snapped, compute dynamically (less ideal)
           Map<Cell, Integer> energyStates = new HashMap<>();
            for (Tile tile : board.getTiles()) {
                Cell cell = tile.getCell();
                if (cell != null) {
                    energyStates.put(cell, cell.getLifePoints());
                }
            }
            return Map.copyOf(energyStates);
        }
        return Map.copyOf(cellEnergyStates);
    }

    /**
     * Returns an immutable snapshot of each cell’s alive/dead state.
     *
     * @return a Map from Cell to Boolean indicating aliveness (true = alive, false
     *         = dead)
     */
    public Map<Cell, Boolean> getCellAlivenessStates() {
        return Map.copyOf(cellAlivenessStates);
    }
    /*public void setCellEnergyStates(Map<Cell, Integer> cellEnergyStates) {
    this.cellEnergyStates = cellEnergyStates;
    }*/
    /**
     * Retrieves the current mood of each cell in this generation.
     *
     * @return a Map from Cell to CellMood representing each cell’s interaction
     *         style
     * @throws UnsupportedOperationException until implemented
     */
    public Map<Cell, CellMood> getMoodStates() {
        // Return the snapped mood states if available.
        if (cellMoodStates.isEmpty() && board != null) { // If not snapped, compute dynamically (less ideal)
           Map<Cell, CellMood> moodStates = new HashMap<>();
            for (Tile tile : board.getTiles()) {
                Cell cell = tile.getCell();
                if (cell != null) {
                    moodStates.put(cell, cell.getMood());
                }
            }
            return Map.copyOf(moodStates);
        }
        return Map.copyOf(cellMoodStates);
    }

    /**
     * Injects the persistent map of cell aliveness states loaded by Hibernate.
     *
     * @param cellAlivenessStates a Map from Cell to Boolean indicating each cell’s
     *                            alive/dead state
     */
    public void setCellAlivenessStates(Map<Cell, Boolean> cellAlivenessStates) {
        this.cellAlivenessStates = cellAlivenessStates;
    }
    public Collection<Cell> getCells() {
        // Prende tutte le tile dalla board, e da ognuna prende la cella
        if (board == null) return Collections.emptyList();
        return board.getTiles().stream()
        .map(Tile::getCell)
        .filter(cell -> cell != null && cell.isAlive())
        .collect(Collectors.toList());
    }

    /**
     * Injects the persistent map of cell energy states loaded by Hibernate.
     *
     * @param cellEnergyStates a Map from Cell to Integer indicating each cell’s life points
     */
    public void setCellEnergyStates(Map<Cell, Integer> cellEnergyStates) {
        this.cellEnergyStates = cellEnergyStates;
    }

    /**
     * Injects the persistent map of cell mood states loaded by Hibernate.
     *
     * @param cellMoodStates a Map from Cell to CellMood indicating each cell’s mood
     */
    public void setCellMoodStates(Map<Cell, CellMood> cellMoodStates) {
        this.cellMoodStates = cellMoodStates;
    }

}
