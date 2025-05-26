package it.polito.extgol;

public class CellRepository  extends GenericExtGOLRepository<Cell, Long> {
    public CellRepository()  { 
        super(Cell.class);  
    }


    public Cell load(Long id) {
        return findById(id).orElse(null);
    }
}


