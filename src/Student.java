// The person who is logged in (role is Student or Admin)
public class Student{
    private int id;
    private String studentNumber;
    private String name;
    private String role;

    public Student(int id, String studentNumber, String name, String role){
        this.id = id;
        this.studentNumber = studentNumber;
        this.name = name;
        this.role = role;
    }

    public int    getId()            { return id;            }
    public String getStudentNumber() { return studentNumber; }
    public String getName()          { return name;          }
    public String getRole()          { return role;          }
    public boolean isAdmin()         { return role.equals("Admin"); }
}
