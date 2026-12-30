interface Printable { describe(): string }
class Person {
  constructor(public id:number, public name:string) {}
  label():string {return this.id+' · '+this.name}
}
class Student extends Person implements Printable {
  constructor(id:number,name:string,public department:string,public marks:number){
    super(id,name)
    if(marks<0 || marks>100) throw new RangeError('Marks must be 0 to 100')
  }
  describe():string {
    const passed:boolean=this.marks>=40
    return this.label()+' · '+this.department+' · '+this.marks+' · '+(passed?'Pass':'Fail')
  }
}
function report(rows:Student[]):void {
  let total=0
  for(const row of rows){console.log(row.describe());total+=row.marks}
  if(rows.length)console.log('Class average: '+(total/rows.length).toFixed(2))
}
const students:Student[]=[new Student(1,'Anu Rao','CSIT',91),new Student(2,'Ravi Kumar','IT',38),new Student(3,'Meera Das','ECE',93)]
report(students)
