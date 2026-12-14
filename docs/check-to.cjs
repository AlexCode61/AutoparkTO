const fs=require('fs'),vm=require('vm'),assert=require('assert');
const read=f=>fs.readFileSync('frontend/src/'+f+'.tsx','utf8');
const page=read('pages/MaintenancePage'), modal=read('components/MaintenanceModals');
async function run(){
let items=null,data=null,vehicles=[],errors=0,calls=0;
const reject=()=>Promise.reject(Error("503"));
const ctx={maintenanceApi:{upcoming:reject,list:reject},setItems:x=>items=x,setData:x=>data=x,filters:{},page:0,toast:{error:()=>errors++},setVehicles:x=>vehicles=x,vehiclesApi:{list:({size})=>{calls++;return Promise.resolve({content:Array.from({length:size},(_,i)=>i+1),totalElements:501,totalPages:2})}}};
const check=async(src,re)=>{let code=src.match(re)[0];await vm.runInNewContext(code,ctx);};
await check(page,/maintenanceApi\.upcoming\(\)[^;]+;/);
assert.deepStrictEqual(Array.from(items),[]);assert(page.includes('items.length === 0'));
console.log('TO-01 | upcoming 503 -> items=[] -> false empty state');
await check(page,/maintenanceApi\s+\.list[^;]+;/);
assert(data===null&&errors===1&&page.includes('!data ? ('));
console.log('TO-02 | list 503 -> toast, data=null -> spinner remains');
await check(modal,/vehiclesApi\.list[^;]+;/);
assert(vehicles.length===500&&calls===1&&!vehicles.includes(501));
console.log('TO-03 | 501 vehicles -> '+calls+' request, '+vehicles.length+' options, #501 unavailable');
}run().catch(e=>{console.error(e);process.exitCode=1});
