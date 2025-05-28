package it.polito.extgol;

import jakarta.persistence.Entity;
import jakarta.persistence.Transient;

@Entity
public class Highlander extends Cell{
    @Transient
    private int generationCount = 0;

    public Highlander(){
        super();
        this.cellType=CellType.HIGHLANDER;
    }

     @Override
    public Boolean evolve(int aliveNeighbors) {
        // Tile effect 
        int modifier = tile.getLifePointModifier();
        this.lifepoints += modifier;

        // Start by assuming the cell retains its current state
        Boolean willLive = this.isAlive;

        // Overpopulation: more than 3 neighbors kills a live cell
        if (aliveNeighbors > 3) {
            willLive = false;
        }
        // Underpopulation: fewer than 2 neighbors kills a live cell
        else if (aliveNeighbors < 2) {
            willLive = false;
        }
        // Respawn: exactly 3 neighbors brings a dead cell to life
        else if (!this.isAlive && aliveNeighbors == 3) {
            willLive = true;
        }
        // Otherwise (2 or 3 neighbors on a live cell) nothing changes and willLive
        // remains true

        // Update lifepoints conditions

        // Only live cells
        if (this.isAlive()){ 
            // life situation
            if (willLive){
                this.lifepoints+=1;
            // death situation
            } else {
                this.lifepoints-=1;
            }
            // rebirth situation
        } else if (willLive){
            this.lifepoints=0;
        } 
        // new life condition
         if (this.lifepoints < 0) {
            willLive = false;
        }

        // Lethal condition
        if (!willLive){
            // Within 3 generation
            if (generationCount<3){
                willLive=true;
                generationCount++;
            } else {
                //actual death
                generationCount=0;
            }
        } else {
            // not lethal conditions
            generationCount=0;
        }

        return willLive;
    }


    @Override
     public void setType(CellType t) {
        this.cellType=t;
    }
}
