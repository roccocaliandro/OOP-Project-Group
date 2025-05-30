package it.polito.extgol;

import java.util.Objects;

/**
 * Signals error conditions specific to the Extended Game of Life.
 *
 * Used to indicate invalid configurations or unexpected states
 * during board evolution or game setup.
 */
public class ExtendedGameOfLifeException extends Exception {

    /**
     * Constructs a new ExtendedGameOfLifeException with the specified detail message.
     *
     * @param message the detail message explaining the reason of the exception
     */
    public ExtendedGameOfLifeException(String message) {
        super(message);
    }

    /**
     * Constructs a new ExtendedGameOfLifeException with the specified detail message and cause exception.
     *
     * @param message the detail message explaining the reason of the exception
     * @param cause the original exception cause of this one
     */
    public ExtendedGameOfLifeException(String message, Throwable cause) {
        super(message, cause);
    }
    private final BoardRepository boardRepository = new BoardRepository();

        public void addBoard(Integer gameId, Integer width, Integer height) throws BoardExistsException {
        // Validazione parametri
        Objects.requireNonNull(gameId, "Game ID cannot be null");
        Objects.requireNonNull(width, "Width cannot be null");
        Objects.requireNonNull(height, "Height cannot be null");
        
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Board dimensions must be positive");
        }
        
        // Verifica che il gioco esista
        Game game = gameRepository.load(gameId);
        if (game == null) {
            throw new IllegalArgumentException("Game with ID " + gameId + " does not exist");
        }
        
        // Verifica che il gioco non abbia già una board
        if (boardRepository.existsByGameId(gameId)) {
            throw new BoardExistsException("Game with ID " + gameId + " already has a board");
        }
        
        // Crea la board estesa con le impostazioni predefinite
        Board board = Board.createExtended(width, height, game);
        
        // Associa la board al gioco
        game.setBoard(board);
        
        // Persiste la board (che automaticamente persisterà tiles e cells per cascade)
        boardRepository.create(board);
        
        // Aggiorna il gioco con la nuova board
        gameRepository.update(game);
    }
    
    /**
     * Adds a board to a game with initial alive cells at specified coordinates.
     * 
     * @param gameId the ID of the game
     * @param width the width of the board
     * @param height the height of the board
     * @param initialAliveCells list of coordinates where cells should be initially alive
     * @throws BoardExistsException if the game already has a board
     */
    public void addBoard(Integer gameId, Integer width, Integer height, List<Coord> initialAliveCells) 
            throws BoardExistsException {
        Objects.requireNonNull(initialAliveCells, "Initial alive cells list cannot be null");
        
        // Prima crea la board base
        addBoard(gameId, width, height);
        
        // Poi imposta le celle vive iniziali
        Game game = gameRepository.load(gameId);
        Board board = game.getBoard();
        
        for (Coord coord : initialAliveCells) {
            if (coord.getX() >= 0 && coord.getX() < width && 
                coord.getY() >= 0 && coord.getY() < height) {
                
                Tile tile = board.getTile(coord);
                if (tile != null && tile.getCell() != null) {
                    tile.getCell().setAlive(true);
                }
            }
        }
        
        // Aggiorna la board nel database
        boardRepository.update(board);
    }
    
    /**
     * Adds a board with initial cells of specific types.
     * 
     * @param gameId the ID of the game
     * @param width the width of the board
     * @param height the height of the board
     * @param cellTypesMap map from coordinates to cell types for initial setup
     * @throws BoardExistsException if the game already has a board
     */
    public void addBoard(Integer gameId, Integer width, Integer height, Map<Coord, CellType> cellTypesMap) 
            throws BoardExistsException {
        Objects.requireNonNull(cellTypesMap, "Cell types map cannot be null");
        
        // Validazione parametri base
        Objects.requireNonNull(gameId, "Game ID cannot be null");
        Objects.requireNonNull(width, "Width cannot be null");
        Objects.requireNonNull(height, "Height cannot be null");
        
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Board dimensions must be positive");
        }
        
        // Verifica che il gioco esista
        Game game = gameRepository.load(gameId);
        if (game == null) {
            throw new IllegalArgumentException("Game with ID " + gameId + " does not exist");
        }
        
        // Verifica che il gioco non abbia già una board
        if (boardRepository.existsByGameId(gameId)) {
            throw new BoardExistsException("Game with ID " + gameId + " already has a board");
        }
        
        // Crea la board estesa
        Board board = Board.createExtended(width, height, game);
        
        // Imposta i tipi di celle specificate
        for (Map.Entry<Coord, CellType> entry : cellTypesMap.entrySet()) {
            Coord coord = entry.getKey();
            CellType type = entry.getValue();
            
            if (coord.getX() >= 0 && coord.getX() < width && 
                coord.getY() >= 0 && coord.getY() < height) {
                
                Tile tile = board.getTile(coord);
                if (tile != null && tile.getCell() != null) {
                    tile.getCell().setType(type);
                    tile.getCell().setAlive(true);
                }
            }
        }
        
        // Associa la board al gioco
        game.setBoard(board);
        
        // Persiste tutto
        boardRepository.create(board);
        gameRepository.update(game);
    }
}