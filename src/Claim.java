public class Claim{
    private int id;
    private int itemId;
    private String itemTitle;
    private String claimant;
    private String studentNumber;
    private String proof;
    private String date;
    private String status;       // Pending, Approved or Rejected

    public Claim(int id, int itemId, String itemTitle, String claimant,
                 String studentNumber, String proof, String date, String status){
        this.id = id;
        this.itemId = itemId;
        this.itemTitle = itemTitle;
        this.claimant = claimant;
        this.studentNumber = studentNumber;
        this.proof = proof;
        this.date = date;
        this.status = status;
    }

    public int    getId()            { return id;            }
    public int    getItemId()        { return itemId;        }
    public String getItemTitle()     { return itemTitle;     }
    public String getClaimant()      { return claimant;      }
    public String getStudentNumber() { return studentNumber; }
    public String getProof()         { return proof;         }
    public String getDate()          { return date;          }
    public String getStatus()        { return status;        }
}
