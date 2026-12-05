// Public information only. Private details are read separately by the admin
public class Item{
    private int id;
    private String type;         // Lost or Found
    private String title;
    private String category;
    private String location;
    private String date;         // YYYY-MM-DD
    private String description;
    private String status;       // Open or Returned

    public Item(int id, String type, String title, String category, String location,
                String date, String description, String status){
        this.id = id;
        this.type = type;
        this.title = title;
        this.category = category;
        this.location = location;
        this.date = date;
        this.description = description;
        this.status = status;
    }

    public int    getId()          { return id;          }
    public String getType()        { return type;        }
    public String getTitle()       { return title;       }
    public String getCategory()    { return category;    }
    public String getLocation()    { return location;    }
    public String getDate()        { return date;        }
    public String getDescription() { return description; }
    public String getStatus()      { return status;      }

    public String toString(){
        return "#" + id + " " + title;
    }
}
